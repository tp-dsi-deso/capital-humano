package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.*;
import com.sorbeterebanado.capital_humano.domain.state.EstadoCuestionarioState;
import com.sorbeterebanado.capital_humano.dto.BloquePreguntasDTO;
import com.sorbeterebanado.capital_humano.dto.CuestionarioCerradoDTO;
import com.sorbeterebanado.capital_humano.dto.CuestionarioFinalizadoDTO;
import com.sorbeterebanado.capital_humano.dto.EstadoSesionCuestionarioDTO;
import com.sorbeterebanado.capital_humano.dto.InstruccionesCuestionarioDTO;
import com.sorbeterebanado.capital_humano.dto.MotivoCierre;
import com.sorbeterebanado.capital_humano.dto.OpcionCuestionarioDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaCuestionarioDTO;
import com.sorbeterebanado.capital_humano.dto.RespuestaDTO;
import com.sorbeterebanado.capital_humano.dto.ResultadoEnvioBloqueDTO;
import com.sorbeterebanado.capital_humano.dto.ResumenReanudacionDTO;
import com.sorbeterebanado.capital_humano.exception.BloqueInvalidoException;
import com.sorbeterebanado.capital_humano.exception.CuestionarioCerradoException;
import com.sorbeterebanado.capital_humano.exception.CuestionarioNoEncontradoException;
import com.sorbeterebanado.capital_humano.exception.EstadoCuestionarioInvalidoException;
import com.sorbeterebanado.capital_humano.repository.ConfiguracionRepository;
import com.sorbeterebanado.capital_humano.repository.CuestionarioRepository;
import com.sorbeterebanado.capital_humano.repository.RespuestaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Servicio encargado de gestionar el ciclo de vida y resolución por bloques de
 * un cuestionario.
 * <p>
 * Reglas de tiempo: el plazo de estado ACTIVO se mide desde
 * {@code fechaCreacion}; el de estado EN_PROCESO siempre desde
 * {@code fechaPrimerIngreso}.
 */
@Service
@RequiredArgsConstructor
@Transactional(noRollbackFor = CuestionarioCerradoException.class)
public class GestorCompletarCuestionario {
    /** Margen para distinguir cierre por tiempo de cierre por accesos en cuestionarios ya cerrados. */
    private static final long TOLERANCIA_CIERRE_SEGUNDOS = 30;

    private final CuestionarioRepository cuestionarioRepository;
    private final RespuestaRepository respuestaRepository;
    private final ConfiguracionRepository configuracionRepository;
    private final CalculadorPuntajeCuestionario calculador;
    private final Clock clock;

    /**
     * Evaluación inicial de sesión. No consume accesos; solo escribe si el cuestionario caducó.
     */
    public EstadoSesionCuestionarioDTO evaluarEstadoSesion(Long cuestionarioId) {
        LocalDateTime ahora = ahora();
        Cuestionario c = cargar(cuestionarioId);
        ConfiguracionGeneral cfg = configuracionVigente(ahora);

        return switch (c.getEstado()) {
            case COMPLETO, INCOMPLETO, SIN_CONTESTAR ->
                EstadoSesionCuestionarioDTO.cerrado(armarCierre(c, motivoDeCerrado(c, cfg), cfg));
            case ACTIVO -> motivoVencimiento(c, cfg, ahora)
                    .map(m -> EstadoSesionCuestionarioDTO.cerrado(caducar(c, m, cfg, ahora)))
                    .orElseGet(() -> EstadoSesionCuestionarioDTO.instrucciones(armarInstruccionesDTO(c, cfg)));
            case EN_PROCESO -> motivoVencimiento(c, cfg, ahora)
                    .or(() -> motivoAccesosAgotados(c, cfg))
                    .map(m -> EstadoSesionCuestionarioDTO.cerrado(caducar(c, m, cfg, ahora)))
                    .orElseGet(() -> EstadoSesionCuestionarioDTO.reanudacion(armarResumenReanudacionDTO(c, cfg, ahora)));
        };
    }

    /**
     * Inicia el cuestionario (ACTIVO -> EN_PROCESO, acceso #1) y devuelve el bloque 1.
     * No sortea preguntas: los bloques vienen fijados.
     *
     * @throws CuestionarioCerradoException si el plazo de activación venció o ya estaba cerrado.
     */
    public BloquePreguntasDTO iniciarCuestionario(Long cuestionarioId) {
        LocalDateTime ahora = ahora();
        Cuestionario c = cargar(cuestionarioId);
        ConfiguracionGeneral cfg = configuracionVigente(ahora);

        exigirNoCerrado(c, cfg);
        exigirEstado(c, EstadoCuestionario.ACTIVO, "iniciar");
        verificarVigencia(c, cfg, ahora);

        c.iniciar(ahora);
        cuestionarioRepository.save(c);
        return armarBloqueActualDTO(c, cfg, ahora);
    }

    /**
     * Reanuda un cuestionario EN_PROCESO consumiendo un nuevo acceso.
     *
     * @throws CuestionarioCerradoException si venció el tiempo o se agotaron los accesos.
     */
    public BloquePreguntasDTO reanudarCuestionario(Long cuestionarioId) {
        LocalDateTime ahora = ahora();
        Cuestionario c = cargar(cuestionarioId);
        ConfiguracionGeneral cfg = configuracionVigente(ahora);

        exigirNoCerrado(c, cfg);
        exigirEstado(c, EstadoCuestionario.EN_PROCESO, "reanudar");
        verificarVigencia(c, cfg, ahora);
        motivoAccesosAgotados(c, cfg).ifPresent(m -> {
            throw new CuestionarioCerradoException(caducar(c, m, cfg, ahora));
        });

        c.reanudar(ahora);
        cuestionarioRepository.save(c);
        return armarBloqueActualDTO(c, cfg, ahora);
    }

    /**
     * Obtiene el bloque pendiente actual sin consumir un nuevo acceso.
     */
    public BloquePreguntasDTO obtenerBloqueActual(Long cuestionarioId) {
        LocalDateTime ahora = ahora();
        Cuestionario c = cargar(cuestionarioId);
        ConfiguracionGeneral cfg = configuracionVigente(ahora);

        exigirNoCerrado(c, cfg);
        exigirEstado(c, EstadoCuestionario.EN_PROCESO, "obtener el bloque actual de");
        verificarVigencia(c, cfg, ahora);
        return armarBloqueActualDTO(c, cfg, ahora);
    }

    /**
     * Expiración en vivo (el temporizador del cliente llegó a 00:00): caduca el cuestionario.
     */
    public CuestionarioCerradoDTO registrarExpiracion(Long cuestionarioId) {
        LocalDateTime ahora = ahora();
        Cuestionario c = cargar(cuestionarioId);
        ConfiguracionGeneral cfg = configuracionVigente(ahora);

        return switch (c.getEstado()) {
            case COMPLETO, INCOMPLETO, SIN_CONTESTAR -> armarCierre(c, motivoDeCerrado(c, cfg), cfg);
            case ACTIVO -> caducar(c, MotivoCierre.TIEMPO_ACTIVO_VENCIDO, cfg, ahora);
            case EN_PROCESO -> caducar(c, MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO, cfg, ahora);
        };
    }

    /**
     * Guarda las respuestas de un bloque. Si era el último, cierra
     * el cuestionario y calcula los puntajes.
     *
     * @throws CuestionarioCerradoException si el tiempo venció en el servidor.
     * @throws BloqueInvalidoException      si el bloque está fuera de secuencia o las respuestas no son
     *                                      exactamente una opción válida por pregunta.
     */
    public ResultadoEnvioBloqueDTO guardarRespuestasBloque(Long cuestionarioId, int nroBloque, List<RespuestaDTO> respuestasDTO) {
        LocalDateTime ahora = ahora();
        Cuestionario c = cargar(cuestionarioId);
        ConfiguracionGeneral cfg = configuracionVigente(ahora);

        exigirNoCerrado(c, cfg);
        exigirEstado(c, EstadoCuestionario.EN_PROCESO, "responder");
        verificarVigencia(c, cfg, ahora);

        BloquePreguntas bloque = primerBloquePendiente(c)
                .orElseThrow(() -> new EstadoCuestionarioInvalidoException("El cuestionario no tiene bloques pendientes"));
        if (bloque.getNumeroBloque() != nroBloque) {
            throw new BloqueInvalidoException("Debe responder el bloque " + bloque.getNumeroBloque()
                    + " y se recibió el " + nroBloque + " (no hay retroceso ni saltos)");
        }
        precargarOpciones(c);
        Map<Long, Opcion> opcionPorPregunta = validarRespuestasDelBloque(bloque, respuestasDTO);

        c.responder();
        List<Respuesta> nuevas = new ArrayList<Respuesta>();
        for (var pregunta : bloque.getPreguntas()) {
            Respuesta respuesta = new Respuesta();
            respuesta.setPregunta(pregunta);
            respuesta.setOpcionElegida(opcionPorPregunta.get(pregunta.getId()));
            respuesta.setFechaHoraRespuesta(ahora);
            c.agregarRespuesta(respuesta);
            nuevas.add(respuesta);
        }
        respuestaRepository.saveAll(nuevas);
        bloque.setCompletado(true);

        Optional<BloquePreguntas> siguiente = primerBloquePendiente(c);
        if (siguiente.isPresent()) {
            cuestionarioRepository.save(c);
            return ResultadoEnvioBloqueDTO.continuar(armarBloquePreguntasDTO(c, siguiente.get(), cfg, ahora));
        }

        c.finalizar(ahora);
        calculador.calcularResultados(c);
        cuestionarioRepository.save(c);
        return ResultadoEnvioBloqueDTO.finalizado(armarFinalizadoDTO(c, cfg));
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(clock);
    }

    /** Bloquea la fila y carga candidato, puesto, bloques y preguntas. */
    private Cuestionario cargar(Long id) {
        cuestionarioRepository.bloquearPorId(id).orElseThrow(() -> new CuestionarioNoEncontradoException(id));
        Cuestionario c = cuestionarioRepository.buscarConBloques(id)
                .orElseThrow(() -> new CuestionarioNoEncontradoException(id));
        cuestionarioRepository.cargarBloquesConPreguntas(id);
        return c;
    }

    /** Inicializa las opciones de todas las preguntas del cuestionario. */
    private void precargarOpciones(Cuestionario c) {
        List<Long> ids = c.getBloques().stream().flatMap(b -> b.getPreguntas().stream()).map(Pregunta::getId).toList();
        if (!ids.isEmpty()) {
            cuestionarioRepository.cargarPreguntasConOpciones(ids);
        }
    }

    private ConfiguracionGeneral configuracionVigente(LocalDateTime ahora) {
        return configuracionRepository.buscarVigentes(ahora, Limit.of(1)).stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No hay una ConfiguracionGeneral vigente"));
    }

    private void exigirNoCerrado(Cuestionario c, ConfiguracionGeneral cfg) {
        if (EstadoCuestionarioState.de(c.getEstado()).esCerrado()) {
            throw new CuestionarioCerradoException(armarCierre(c, motivoDeCerrado(c, cfg), cfg));
        }
    }

    private void exigirEstado(Cuestionario c, EstadoCuestionario esperado, String operacion) {
        if (c.getEstado() != esperado) {
            throw new EstadoCuestionarioInvalidoException(
                    "No se puede " + operacion + " un cuestionario en estado " + c.getEstado());
        }
    }

    /** Valida vigencia de tiempo; si venció caduca, persiste y lanza el cierre. */
    private void verificarVigencia(Cuestionario c, ConfiguracionGeneral cfg, LocalDateTime ahora) {
        motivoVencimiento(c, cfg, ahora).ifPresent(m -> {
            throw new CuestionarioCerradoException(caducar(c, m, cfg, ahora));
        });
    }

    private Optional<MotivoCierre> motivoVencimiento(Cuestionario c, ConfiguracionGeneral cfg, LocalDateTime ahora) {
        return switch (c.getEstado()) {
            case ACTIVO -> superaPlazo(c.getFechaCreacion(), cfg.getTiempoMaxActivoMinutos(), ahora)
                    ? Optional.of(MotivoCierre.TIEMPO_ACTIVO_VENCIDO) : Optional.empty();
            case EN_PROCESO -> superaPlazo(c.getFechaPrimerIngreso(), cfg.getTiempoMaxEnProcesoMinutos(), ahora)
                    ? Optional.of(MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO) : Optional.empty();
            default -> Optional.empty();
        };
    }

    private Optional<MotivoCierre> motivoAccesosAgotados(Cuestionario c, ConfiguracionGeneral cfg) {
        return c.getEstado() == EstadoCuestionario.EN_PROCESO && c.getCantAccesos() >= cfg.getCantMaxAccesos()
                ? Optional.of(MotivoCierre.ACCESOS_AGOTADOS) : Optional.empty();
    }

    private static boolean superaPlazo(LocalDateTime desde, int maxMinutos, LocalDateTime ahora) {
        return Duration.between(desde, ahora).compareTo(Duration.ofMinutes(maxMinutos)) > 0;
    }

    /** Segundos restantes desde {@code fechaPrimerIngreso}, calculados en el servidor (mínimo 0). */
    private long calcularTiempoRestanteSegundos(Cuestionario c, ConfiguracionGeneral cfg, LocalDateTime ahora) {
        long total = cfg.getTiempoMaxEnProcesoMinutos() * 60L;
        return Math.max(0, total - Duration.between(c.getFechaPrimerIngreso(), ahora).toSeconds());
    }

    /** Transiciona por State (ACTIVO -> SIN_CONTESTAR / EN_PROCESO -> INCOMPLETO), persiste y arma el cierre. */
    private CuestionarioCerradoDTO caducar(Cuestionario c, MotivoCierre motivo, ConfiguracionGeneral cfg,
            LocalDateTime ahora) {
        c.caducar(ahora);
        cuestionarioRepository.save(c);
        return armarCierre(c, motivo, cfg);
    }

    /**
     * Motivo de un cuestionario ya cerrado. El motivo no se persiste, así que para INCOMPLETO se infiere.
     */
    private MotivoCierre motivoDeCerrado(Cuestionario c, ConfiguracionGeneral cfg) {
        return switch (c.getEstado()) {
            case SIN_CONTESTAR -> MotivoCierre.TIEMPO_ACTIVO_VENCIDO;
            case COMPLETO -> MotivoCierre.CUESTIONARIO_COMPLETADO;
            default -> {
                LocalDateTime fin = c.getFechaHoraFinalizacion();
                LocalDateTime inicio = c.getFechaPrimerIngreso();
                boolean antesDelLimite = fin != null && inicio != null && fin.isBefore(
                        inicio.plusMinutes(cfg.getTiempoMaxEnProcesoMinutos()).minusSeconds(TOLERANCIA_CIERRE_SEGUNDOS));
                yield c.getCantAccesos() >= cfg.getCantMaxAccesos() && antesDelLimite
                        ? MotivoCierre.ACCESOS_AGOTADOS : MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO;
            }
        };
    }

    private Optional<BloquePreguntas> primerBloquePendiente(Cuestionario c) {
        return c.getBloques().stream().filter(b -> !b.isCompletado())
                .min(Comparator.comparingInt(BloquePreguntas::getNumeroBloque));
    }

    /**
     * Exige una respuesta por cada pregunta del bloque, sin duplicados ni ajenas, y que cada opción
     * pertenezca a su pregunta. Devuelve la opción elegida por id de pregunta.
     */
    private Map<Long, Opcion> validarRespuestasDelBloque(BloquePreguntas bloque, List<RespuestaDTO> respuestasDTO) {
        if (respuestasDTO == null || respuestasDTO.isEmpty()) {
            throw new BloqueInvalidoException("El bloque " + bloque.getNumeroBloque() + " no tiene respuestas");
        }
        Map<Long, Long> elegidas = new HashMap<Long, Long>();
        for (var dto : respuestasDTO) {
            if (dto == null || dto.idPregunta() == null || dto.idOpcion() == null) {
                throw new BloqueInvalidoException("Hay una respuesta sin pregunta u opción");
            }
            if (elegidas.put(dto.idPregunta(), dto.idOpcion()) != null) {
                throw new BloqueInvalidoException("La pregunta " + dto.idPregunta() + " está respondida más de una vez");
            }
        }
        if (elegidas.size() != bloque.getPreguntas().size()) {
            throw new BloqueInvalidoException("Se esperaban " + bloque.getPreguntas().size()
                    + " respuestas para el bloque " + bloque.getNumeroBloque() + " y se recibieron " + elegidas.size());
        }
        Map<Long, Opcion> resultado = new HashMap<Long, Opcion>();
        for (var pregunta : bloque.getPreguntas()) {
            Long idOpcion = elegidas.get(pregunta.getId());
            if (idOpcion == null) {
                throw new BloqueInvalidoException("Falta la respuesta a la pregunta " + pregunta.getId());
            }
            Opcion opcion = pregunta.getOpciones().stream().filter(o -> o.getId().equals(idOpcion)).findFirst()
                    .orElseThrow(() -> new BloqueInvalidoException(
                            "La opción " + idOpcion + " no pertenece a la pregunta " + pregunta.getId()));
            resultado.put(pregunta.getId(), opcion);
        }
        return resultado;
    }

    private BloquePreguntasDTO armarBloqueActualDTO(Cuestionario c, ConfiguracionGeneral cfg, LocalDateTime ahora) {
        precargarOpciones(c);
        BloquePreguntas bloque = primerBloquePendiente(c)
                .orElseThrow(() -> new EstadoCuestionarioInvalidoException("El cuestionario no tiene bloques pendientes"));
        return armarBloquePreguntasDTO(c, bloque, cfg, ahora);
    }

    private BloquePreguntasDTO armarBloquePreguntasDTO(Cuestionario c, BloquePreguntas bloque,
            ConfiguracionGeneral cfg, LocalDateTime ahora) {
        Puesto puesto = c.puestoEvaluado();
        Candidato candidato = c.getCandidato();
        int inicial = 1 + c.getBloques().stream().filter(b -> b.getNumeroBloque() < bloque.getNumeroBloque())
                .mapToInt(b -> b.getPreguntas().size()).sum();
        List<PreguntaCuestionarioDTO> preguntas = new ArrayList<PreguntaCuestionarioDTO>();
        int correlativo = inicial;
        for (var p : bloque.getPreguntas()) {
            var opciones = p.getOpciones().stream()
                    .sorted(Comparator.comparing(Opcion::getOrdenVisualizacion,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .map(o -> new OpcionCuestionarioDTO(o.getId(),
                            o.getOrdenVisualizacion() == null ? 0 : o.getOrdenVisualizacion(), o.getDescripcion()))
                    .toList();
            preguntas.add(new PreguntaCuestionarioDTO(p.getId(), correlativo++, p.getEnunciado(), opciones));
        }
        return new BloquePreguntasDTO(
                c.getId(),
                nombreCompleto(candidato),
                puesto.getNombre(),
                puesto.getEmpresa().getNombre(),
                candidato.getTipoDoc(),
                candidato.getNroDoc(),
                bloque.getNumeroBloque(),
                c.getBloques().size(),
                inicial,
                totalPreguntas(c),
                calcularTiempoRestanteSegundos(c, cfg, ahora),
                c.getCantAccesos(),
                cfg.getCantMaxAccesos(),
                List.copyOf(preguntas));
    }

    private InstruccionesCuestionarioDTO armarInstruccionesDTO(Cuestionario c, ConfiguracionGeneral cfg) {
        Puesto puesto = c.puestoEvaluado();
        Candidato candidato = c.getCandidato();
        return new InstruccionesCuestionarioDTO(c.getId(), nombreCompleto(candidato), puesto.getNombre(),
                puesto.getEmpresa().getNombre(), candidato.getTipoDoc(), candidato.getNroDoc(),
                cfg.getTiempoMaxEnProcesoMinutos(), cfg.getCantMaxAccesos(), c.getBloques().size(),
                cfg.getCantPreguntasPorBloque(), totalPreguntas(c), cfg.getInstruccionesCuestionario());
    }

    private ResumenReanudacionDTO armarResumenReanudacionDTO(Cuestionario c, ConfiguracionGeneral cfg,
            LocalDateTime ahora) {
        Puesto puesto = c.puestoEvaluado();
        Candidato candidato = c.getCandidato();
        BloquePreguntas pendiente = primerBloquePendiente(c)
                .orElseThrow(
                        () -> new EstadoCuestionarioInvalidoException("El cuestionario no tiene bloques pendientes"));
        return new ResumenReanudacionDTO(c.getId(), nombreCompleto(candidato), puesto.getNombre(),
                puesto.getEmpresa().getNombre(), candidato.getTipoDoc(), candidato.getNroDoc(),
                calcularTiempoRestanteSegundos(c, cfg, ahora), c.getCantAccesos(), cfg.getCantMaxAccesos(),
                bloquesCompletados(c), c.getBloques().size(), pendiente.getNumeroBloque(),
                cfg.getInstruccionesCuestionario());
    }

    private CuestionarioCerradoDTO armarCierre(Cuestionario c, MotivoCierre motivo, ConfiguracionGeneral cfg) {
        Puesto puesto = c.puestoEvaluado();
        Candidato candidato = c.getCandidato();
        return new CuestionarioCerradoDTO(
                c.getId(),
                c.getEstado(),
                motivo,
                motivo.getMensaje(),
                c.getFechaHoraFinalizacion(),
                nombreCompleto(candidato),
                puesto.getNombre(),
                puesto.getEmpresa().getNombre(),
                candidato.getTipoDoc(),
                candidato.getNroDoc(),
                cfg.getTiempoMaxEnProcesoMinutos(),
                cfg.getTiempoMaxActivoMinutos(),
                c.getCantAccesos(),
                cfg.getCantMaxAccesos(),
                calcularTiempoOcupadoSegundos(c),
                preguntasContestadas(c),
                bloquesCompletados(c),
                c.getBloques().size());
    }

    /** Confidencialidad: nunca expone puntajes al candidato. */
    private CuestionarioFinalizadoDTO armarFinalizadoDTO(Cuestionario c, ConfiguracionGeneral cfg) {
        Puesto puesto = c.puestoEvaluado();
        Candidato candidato = c.getCandidato();
        return new CuestionarioFinalizadoDTO(
                c.getId(),
                nombreCompleto(candidato),
                puesto.getNombre(),
                puesto.getEmpresa().getNombre(),
                candidato.getTipoDoc(),
                candidato.getNroDoc(),
                c.getFechaHoraFinalizacion(),
                c.getCantAccesos(),
                cfg.getCantMaxAccesos(),
                calcularTiempoOcupadoSegundos(c),
                preguntasContestadas(c),
                c.getBloques().size());
    }

    private static long calcularTiempoOcupadoSegundos(Cuestionario c) {
        if (c.getFechaPrimerIngreso() == null || c.getFechaHoraFinalizacion() == null) {
            return 0L;
        }
        return Math.max(0L, Duration.between(c.getFechaPrimerIngreso(), c.getFechaHoraFinalizacion()).toSeconds());
    }

    private static int bloquesCompletados(Cuestionario c) {
        return (int) c.getBloques().stream().filter(BloquePreguntas::isCompletado).count();
    }

    private static int preguntasContestadas(Cuestionario c) {
        return c.getBloques().stream()
                .filter(BloquePreguntas::isCompletado)
                .mapToInt(b -> b.getPreguntas().size())
                .sum();
    }

    private static int totalPreguntas(Cuestionario c) {
        return c.getBloques().stream().mapToInt(b -> b.getPreguntas().size()).sum();
    }

    private static String nombreCompleto(Candidato candidato) {
        return (candidato.getNombre() + " " + candidato.getApellido()).trim();
    }
}