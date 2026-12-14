package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.BloquePreguntas;
import com.sorbeterebanado.capital_humano.domain.Candidato;
import com.sorbeterebanado.capital_humano.domain.ConfiguracionGeneral;
import com.sorbeterebanado.capital_humano.domain.Consultor;
import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.domain.Evaluacion;
import com.sorbeterebanado.capital_humano.domain.Factor;
import com.sorbeterebanado.capital_humano.domain.Pregunta;
import com.sorbeterebanado.capital_humano.domain.Puesto;
import com.sorbeterebanado.capital_humano.dto.CandidatoBusquedaDTO;
import com.sorbeterebanado.capital_humano.dto.CompetenciaEvaluacionDTO;
import com.sorbeterebanado.capital_humano.dto.CuestionarioGeneradoDTO;
import com.sorbeterebanado.capital_humano.dto.EmpresaDTO;
import com.sorbeterebanado.capital_humano.dto.EstadoDisponibilidadCandidato;
import com.sorbeterebanado.capital_humano.dto.EvaluacionAltaDTO;
import com.sorbeterebanado.capital_humano.dto.EvaluacionGeneradaDTO;
import com.sorbeterebanado.capital_humano.dto.FactorEvaluacionDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoBusquedaDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoDetalleDTO;
import com.sorbeterebanado.capital_humano.exception.RecursoNoEncontradoException;
import com.sorbeterebanado.capital_humano.exception.ReglaNegocioException;
import com.sorbeterebanado.capital_humano.exception.ValidacionNegocioException;
import com.sorbeterebanado.capital_humano.repository.dao.CandidatoDAO;
import com.sorbeterebanado.capital_humano.repository.dao.ConfiguracionDAO;
import com.sorbeterebanado.capital_humano.repository.dao.ConsultorDAO;
import com.sorbeterebanado.capital_humano.repository.dao.CuestionarioDAO;
import com.sorbeterebanado.capital_humano.repository.dao.EvaluacionDAO;
import com.sorbeterebanado.capital_humano.repository.dao.PreguntaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.PuestoDAO;
import com.sorbeterebanado.capital_humano.repository.projection.DisponibilidadFactor;
import com.sorbeterebanado.capital_humano.exportacion.DetalleClaveCandidato;
import com.sorbeterebanado.capital_humano.exportacion.DocumentoExportado;
import com.sorbeterebanado.capital_humano.exportacion.FactoriaExportador;
import com.sorbeterebanado.capital_humano.exportacion.FormatoExportacion;
import com.sorbeterebanado.capital_humano.exportacion.IExportadorFormato;
import com.sorbeterebanado.capital_humano.exportacion.ReporteClavesEvaluacion;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.dto.CandidatoEstadoEvaluacionResponseDTO;
import com.sorbeterebanado.capital_humano.dto.UltimaEvaluacionConsultorResponseDTO;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import java.util.Comparator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Locale;

/**
 * Orquesta la búsqueda de candidatos con su disponibilidad, la validación de
 * puestos y competencias evaluables, la generación de evaluaciones con claves
 * aleatorias únicas y el armado aleatorio de bloques de preguntas.
 */
@Service
public class GestorEvaluacionCandidato {

    private static final int PREGUNTAS_POR_FACTOR = Factor.MINIMO_PREGUNTAS_EVALUACION;
    private static final int LONGITUD_CLAVE = 8;
    private static final int MAX_INTENTOS_CLAVE = 20;
    private static final String LETRAS_CLAVE = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String DIGITOS_CLAVE = "23456789";
    private static final String ALFABETO_CLAVE = LETRAS_CLAVE + DIGITOS_CLAVE;

    private final CandidatoDAO candidatoDAO;
    private final PuestoDAO puestoDAO;
    private final ConsultorDAO consultorDAO;
    private final EvaluacionDAO evaluacionDAO;
    private final CuestionarioDAO cuestionarioDAO;
    private final PreguntaDAO preguntaDAO;
    private final ConfiguracionDAO configuracionDAO;
    private final FactoriaExportador factoriaExportador;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    /**
     * Crea el gestor inyectando los DAOs y componentes necesarios.
     *
     * @param candidatoDAO       acceso a datos de candidatos.
     * @param puestoDAO          acceso a datos de puestos y disponibilidad de
     *                           preguntas.
     * @param consultorDAO       acceso a datos de consultores.
     * @param evaluacionDAO      persistencia y consulta de evaluaciones.
     * @param cuestionarioDAO    verificación de unicidad de claves de ingreso.
     * @param preguntaDAO        consulta de preguntas activas por factor para el
     *                           sorteo.
     * @param configuracionDAO   consulta de la configuración general vigente.
     * @param factoriaExportador fábrica de exportadores de reportes por formato.
     * @param clock              reloj del sistema usado para verificar vencimientos de cuestionarios.
     */
    public GestorEvaluacionCandidato(
            CandidatoDAO candidatoDAO,
            PuestoDAO puestoDAO,
            ConsultorDAO consultorDAO,
            EvaluacionDAO evaluacionDAO,
            CuestionarioDAO cuestionarioDAO,
            PreguntaDAO preguntaDAO,
            ConfiguracionDAO configuracionDAO,
            FactoriaExportador factoriaExportador,
            Clock clock     ) {
        this.candidatoDAO = candidatoDAO;
        this.puestoDAO = puestoDAO;
        this.consultorDAO = consultorDAO;
        this.evaluacionDAO = evaluacionDAO;
        this.cuestionarioDAO = cuestionarioDAO;
        this.preguntaDAO = preguntaDAO;
        this.configuracionDAO = configuracionDAO;
        this.factoriaExportador = factoriaExportador;
        this.clock = clock;
    }

    /**
     * Busca candidatos activos según criterios opcionales e indica si cada uno
     * está disponible para ser evaluado o bloqueado por un cuestionario abierto.
     *
     * @param apellido     texto contenido en el apellido (opcional).
     * @param nombre       texto contenido en el nombre (opcional).
     * @param nroCandidato identificador exacto del candidato (opcional).
     * @param estados      filtros de disponibilidad seleccionados; {@code null} o
     *                     vacío incluye ambos.
     * @return lista ordenada de candidatos coincidentes con su indicador de
     *         evaluabilidad.
     * @throws ValidacionNegocioException si {@code nroCandidato} es menor o igual a
     *                                    cero.
     */
    @Transactional(readOnly = true)
    public List<CandidatoBusquedaDTO> buscarCandidatos(
            String apellido,
            String nombre,
            Long nroCandidato,
            Set<EstadoDisponibilidadCandidato> estados) {

        if (nroCandidato != null && nroCandidato <= 0) {
            throw new ValidacionNegocioException("El número de candidato debe ser mayor a cero.");
        }

        boolean sinFiltroEstado = (estados == null || estados.isEmpty());
        boolean incluirDisponibles = sinFiltroEstado || estados.contains(EstadoDisponibilidadCandidato.DISPONIBLE);
        boolean incluirBloqueados = sinFiltroEstado || estados.contains(EstadoDisponibilidadCandidato.BLOQUEADO);

        // Si solo se piden disponibles, basta con una única consulta SQL.
        if (incluirDisponibles && !incluirBloqueados) {
            return candidatoDAO.buscarCandidatosEvaluables(nroCandidato, apellido, nombre).stream()
                    .map(c -> aCandidatoBusquedaDTO(c, true))
                    .toList();
        }

        Set<Candidato> todos = candidatoDAO.buscarCandidatos(nroCandidato, apellido, nombre);
        if (todos.isEmpty()) {
            return List.of();
        }

        List<Long> idsCandidatos = todos.stream()
                .map(Candidato::getNro)
                .toList();
        Set<Long> idsBloqueados = candidatoDAO.buscarNrosConCuestionarioActivoOEnProceso(idsCandidatos);

        if (!incluirDisponibles) {
            return todos.stream()
                    .filter(c -> idsBloqueados.contains(c.getNro()))
                    .map(c -> aCandidatoBusquedaDTO(c, false))
                    .toList();
        }

        return todos.stream()
                .map(c -> aCandidatoBusquedaDTO(c, !idsBloqueados.contains(c.getNro())))
                .toList();
    }

    /**
     * Lista el catálogo completo de puestos activos con su empresa cliente
     * para poblar los selectores de la fase 2 del asistente.
     *
     * @return lista de puestos activos ordenados por nombre.
     */
    @Transactional(readOnly = true)
    public List<PuestoBusquedaDTO> buscarPuestos() {
        return puestoDAO.buscarTodos().stream()
                .map(this::aPuestoBusquedaDTO)
                .toList();
    }

    /**
     * Obtiene el detalle de competencias, factores y disponibilidad de preguntas
     * de un puesto activo, determinando si cumple las condiciones para evaluarse.
     *
     * @param puestoId identificador del puesto seleccionado.
     * @return detalle del puesto con el estado de evaluabilidad en todos los
     *         niveles.
     * @throws ValidacionNegocioException   si {@code puestoId} es nulo o menor o
     *                                      igual a cero.
     * @throws RecursoNoEncontradoException si el puesto no existe o está dado de
     *                                      baja.
     */
    @Transactional(readOnly = true)
    public PuestoDetalleDTO obtenerDetallePuesto(Long puestoId) {
        if (puestoId == null || puestoId <= 0) {
            throw new ValidacionNegocioException("El código de puesto debe ser mayor a cero.");
        }

        Puesto puesto = puestoDAO.buscarPorId(puestoId);
        if (puesto == null) {
            throw new RecursoNoEncontradoException("No se encontró el puesto solicitado.");
        }

        return armarDetallePuesto(puesto);
    }

    /**
     * Genera y persiste atómicamente una evaluación para un puesto y un conjunto
     * de candidatos, creando sus cuestionarios en estado {@code ACTIVO}, claves
     * aleatorias únicas de 8 caracteres y bloques de preguntas sorteados al azar.
     *
     * @param datos         identificador del puesto e IDs de los candidatos a
     *                      evaluar.
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @return resumen de la evaluación creada con las claves asignadas a cada
     *         candidato.
     * @throws ValidacionNegocioException   si faltan el consultor autenticado o los
     *                                      datos de la evaluación
     * @throws RecursoNoEncontradoException si no existen el consultor, el puesto o
     *                                      algún candidato.
     * @throws ReglaNegocioException        si falta configuración vigente, el
     *                                      puesto no es evaluable
     *                                      o algún candidato posee un cuestionario
     *                                      activo o en proceso.
     */
    @Transactional
    public EvaluacionGeneradaDTO generarEvaluacion(EvaluacionAltaDTO datos, String usuarioIdLdap) {
        if (usuarioIdLdap == null || usuarioIdLdap.isBlank()) {
            throw new ValidacionNegocioException("No se pudo identificar al consultor autenticado.");
        }
        if (datos == null) {
            throw new ValidacionNegocioException("Los datos de la evaluación son obligatorios.");
        }

        Set<Long> candidatosNros = new LinkedHashSet<>(datos.candidatosNros());

        Consultor consultor = consultorDAO.buscarPorIdLdap(usuarioIdLdap.trim().toUpperCase(Locale.ROOT));
        if (consultor == null) {
            throw new RecursoNoEncontradoException("No se encontró el consultor autenticado.");
        }

        Puesto puesto = puestoDAO.buscarPorId(datos.puestoId());
        if (puesto == null) {
            throw new RecursoNoEncontradoException("No se encontró el puesto seleccionado.");
        }

        ConfiguracionGeneral configuracion = configuracionDAO.buscarConfiguracionVigente();
        if (configuracion == null || configuracion.getCantPreguntasPorBloque() <= 0) {
            throw new ReglaNegocioException(
                    "CONFIGURACION_NO_DISPONIBLE",
                    "No existe una configuración general vigente válida para armar los cuestionarios.");
        }

        // Re-validación de evaluabilidad del puesto en el servidor.
        PuestoDetalleDTO detallePuesto = armarDetallePuesto(puesto);
        if (!detallePuesto.evaluable()) {
            List<String> competenciasInvalidas = detallePuesto.competencias().stream()
                    .filter(c -> !c.evaluable())
                    .map(CompetenciaEvaluacionDTO::nombre)
                    .toList();
            throw new ReglaNegocioException(
                    "PUESTO_NO_EVALUABLE",
                    "El puesto seleccionado no puede ser evaluado porque posee competencias sin factores válidos.",
                    competenciasInvalidas);
        }

        // Re-validación de existencia y disponibilidad de todos los candidatos.
        Set<Long> idsBloqueados = candidatoDAO.buscarNrosConCuestionarioActivoOEnProceso(candidatosNros);
        List<Candidato> candidatos = new ArrayList<>();
        List<String> candidatosBloqueados = new ArrayList<>();
        for (Long candidatoNro : candidatosNros) {
            Candidato candidato = candidatoDAO.buscarPorNro(candidatoNro);
            if (candidato == null) {
                throw new RecursoNoEncontradoException(
                        "No se encontró el candidato con número " + candidatoNro + ".");
            }
            if (idsBloqueados.contains(candidato.getNro())) {
                candidatosBloqueados.add(candidato.getApellido() + ", " + candidato.getNombre());
            } else {
                candidatos.add(candidato);
            }
        }

        if (!candidatosBloqueados.isEmpty()) {
            throw new ReglaNegocioException(
                    "CANDIDATO_BLOQUEADO",
                    "Uno o más candidatos ya poseen un cuestionario activo o en proceso y no pueden ser evaluados.",
                    candidatosBloqueados);
        }

        // Precarga única del banco de preguntas activas por cada factor evaluable del
        // puesto.
        Map<Long, List<Pregunta>> bancoPreguntasPorFactor = cargarBancoPreguntas(detallePuesto);
        int preguntasPorBloque = configuracion.getCantPreguntasPorBloque();

        Evaluacion evaluacion = Evaluacion.builder()
                .fechaCreacion(LocalDateTime.now())
                .consultor(consultor)
                .puesto(puesto)
                .build();

        Set<String> clavesEnLote = new HashSet<>();
        for (Candidato candidato : candidatos) {
            String clave = generarClaveUnica(clavesEnLote);
            Cuestionario cuestionario = evaluacion.agregarCuestionario(candidato, clave, configuracion);
            asignarBloquesDePreguntas(cuestionario, bancoPreguntasPorFactor, preguntasPorBloque);
        }
        boolean insertada = evaluacionDAO.insertar(evaluacion);
        if (!insertada) {
            throw new IllegalStateException("No se pudo guardar la evaluación en la base de datos.");
        }

        return armarEvaluacionGeneradaDTO(evaluacion);
    }

    /**
     * Exporta el listado de candidatos y sus claves de ingreso correspondientes a
     * una evaluación en formato PDF o Excel mediante el patrón Bridge.
     *
     * @param evaluacionId identificador de la evaluación generada.
     * @param formato      formato de salida deseado ({@code PDF} o {@code EXCEL}).
     * @return documento binario listo para descargar.
     * @throws ValidacionNegocioException   si el identificador o el formato no son
     *                                      válidos.
     * @throws RecursoNoEncontradoException si no existe la evaluación solicitada.
     */
    @Transactional(readOnly = true)
    public DocumentoExportado exportarClavesEvaluacion(Long evaluacionId, FormatoExportacion formato) {
        if (evaluacionId == null || evaluacionId <= 0) {
            throw new ValidacionNegocioException("El código de evaluación debe ser mayor a cero.");
        }
        if (formato == null) {
            throw new ValidacionNegocioException("Debe indicar un formato de exportación válido (PDF o EXCEL).");
        }

        Evaluacion evaluacion = evaluacionDAO.buscarPorId(evaluacionId);
        if (evaluacion == null) {
            throw new RecursoNoEncontradoException("No se encontró la evaluación solicitada.");
        }

        List<DetalleClaveCandidato> detalles = evaluacion.getCuestionarios().stream()
                .sorted(Comparator.comparing(c -> c.getCandidato().getNro()))
                .map(c -> new DetalleClaveCandidato(
                        c.getCandidato().getNro(),
                        c.getCandidato().getApellido(),
                        c.getCandidato().getNombre(),
                        c.getCandidato().getTipoDoc(),
                        c.getCandidato().getNroDoc(),
                        c.getClaveIngreso()))
                .toList();

        IExportadorFormato exportador = factoriaExportador.obtenerExportador(formato);
        ReporteClavesEvaluacion reporte = new ReporteClavesEvaluacion(
                evaluacion.getId(),
                evaluacion.getPuesto().getNombre(),
                evaluacion.getPuesto().getEmpresa().getNombre(),
                evaluacion.getFechaCreacion(),
                detalles,
                exportador);

        return reporte.exportar();
    }

    /**
     * Obtiene el resumen de la última evaluación creada por el consultor activo
     * junto con el estado efectivo de cada cuestionario en tiempo real.
     *
     * @param usuarioIdLdap usuario LDAP del consultor autenticado.
     * @return resumen de la última evaluación, o vacío si el consultor aún no creó ninguna.
     * @throws ValidacionNegocioException si falta identificar al consultor.
     */
    @Transactional(readOnly = true)
    public Optional<UltimaEvaluacionConsultorResponseDTO> obtenerUltimaEvaluacionConsultor(String usuarioIdLdap) {
        if (usuarioIdLdap == null || usuarioIdLdap.isBlank()) {
            throw new ValidacionNegocioException("No se pudo identificar al consultor autenticado.");
        }

        String ldapNormalizado = usuarioIdLdap.trim().toUpperCase(Locale.ROOT);
        Evaluacion evaluacion = evaluacionDAO.buscarUltimaPorConsultor(ldapNormalizado);
        if (evaluacion == null) {
            return Optional.empty();
        }

        // Ordena candidatos alfabéticamente y arma cada DTO con su estado actual.
        LocalDateTime ahora = LocalDateTime.now(clock);
        List<CandidatoEstadoEvaluacionResponseDTO> candidatos = evaluacion.getCuestionarios().stream()
                .sorted(Comparator
                        .comparing((Cuestionario c) -> c.getCandidato().getApellido(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(c -> c.getCandidato().getNombre(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(c -> c.getCandidato().getNro()))
                .map(c -> new CandidatoEstadoEvaluacionResponseDTO(
                        c.getCandidato().getNro(),
                        c.getCandidato().getNombre(),
                        c.getCandidato().getApellido(),
                        calcularEstadoEfectivo(c, ahora)))
                .toList();
        
        // Cuenta cantidad de candidatos con el cuestionario completo.
        int cantidadCompletos = (int) candidatos.stream()
                .filter(c -> c.estado() == EstadoCuestionario.COMPLETO)
                .count();

        return Optional.of(new UltimaEvaluacionConsultorResponseDTO(
                evaluacion.getId(),
                evaluacion.getPuesto().getId(),
                evaluacion.getPuesto().getNombre(),
                evaluacion.getPuesto().getEmpresa().getNombre(),
                evaluacion.getFechaCreacion(),
                cantidadCompletos,
                candidatos.size(),
                candidatos));
    }

    // Métodos auxiliares privados

    /**
     * Construye el detalle de evaluabilidad del puesto a partir de la proyección
     * SQL de disponibilidad de preguntas por competencia y factor.
     *
     * @param puesto puesto activo previamente cargado con su empresa.
     * @return detalle del puesto con flags de evaluabilidad por factor, competencia
     *         y puesto.
     */
    private PuestoDetalleDTO armarDetallePuesto(Puesto puesto) {
        List<DisponibilidadFactor> filas = puestoDAO.buscarDisponibilidadPreguntas(puesto.getId());

        // Arma los FactorEvaluacionDTO
        Map<Long, AcumuladorCompetencia> porCompetencia = new LinkedHashMap<>();
        for (DisponibilidadFactor fila : filas) {
            AcumuladorCompetencia acumulador = porCompetencia.computeIfAbsent(
                    fila.competenciaId(),
                    id -> new AcumuladorCompetencia(id, fila.competenciaNombre(), fila.puntajeMinimo()));

            // Si factorId es null, la competencia activa no posee factores activos.
            if (fila.factorId() != null) {
                int cantPreguntas = Math.toIntExact(fila.preguntasActivas());
                boolean factorEvaluable = cantPreguntas >= PREGUNTAS_POR_FACTOR;
                acumulador.factores.add(new FactorEvaluacionDTO(
                        fila.factorId(),
                        fila.factorNombre(),
                        cantPreguntas,
                        factorEvaluable));
            }
        }

        // Arma los CompetenciaEvaluacionDTO (que contiene FactorEvaluacionDTO)
        List<CompetenciaEvaluacionDTO> competenciasDTO = new ArrayList<>();
        for (AcumuladorCompetencia acc : porCompetencia.values()) {
            boolean competenciaEvaluable = acc.factores.stream().anyMatch(FactorEvaluacionDTO::evaluable);
            competenciasDTO.add(new CompetenciaEvaluacionDTO(
                    acc.id,
                    acc.nombre,
                    acc.puntajeMinimo,
                    competenciaEvaluable,
                    List.copyOf(acc.factores)));
        }

        boolean puestoEvaluable = !competenciasDTO.isEmpty()
                && competenciasDTO.stream().allMatch(CompetenciaEvaluacionDTO::evaluable);

        // Arma el PuestoDetalleDTO (que contiene CompetenciaEvaluacionDTO)
        return new PuestoDetalleDTO(
                puesto.getId(),
                puesto.getNombre(),
                puesto.getDescripcion(),
                aEmpresaDTO(puesto),
                competenciasDTO,
                puestoEvaluable);
    }

    /**
     * Precarga en memoria las preguntas activas de todos los factores evaluables
     * del puesto.
     *
     * @param detallePuesto detalle validado del puesto.
     * @return mapa de {@code factorId -> lista de preguntas activas}.
     * @throws ReglaNegocioException si algún factor evaluable dejó de cumplir el
     *                               mínimo requerido.
     */
    private Map<Long, List<Pregunta>> cargarBancoPreguntas(PuestoDetalleDTO detallePuesto) {
        Map<Long, List<Pregunta>> banco = new LinkedHashMap<>();
        for (CompetenciaEvaluacionDTO competencia : detallePuesto.competencias()) {
            for (FactorEvaluacionDTO factor : competencia.factores()) {
                if (!factor.evaluable()) {
                    continue;
                }
                List<Pregunta> preguntas = new ArrayList<>(preguntaDAO.buscarPorFactor(factor.id()));
                if (preguntas.size() < PREGUNTAS_POR_FACTOR) {
                    throw new ReglaNegocioException(
                            "PUESTO_NO_EVALUABLE",
                            "El factor \"" + factor.nombre() + "\" ya no posee el mínimo de preguntas activas.");
                }
                banco.put(factor.id(), preguntas);
            }
        }
        return banco;
    }

    /**
     * Sortea aleatoriamente 2 preguntas por cada factor válido, mezcla todas las
     * preguntas entre sí y las agrupa en bloques secuenciales dentro del
     * cuestionario.
     *
     * @param cuestionario       cuestionario recién creado al que se le asignarán
     *                           los bloques.
     * @param bancoPorFactor     preguntas activas disponibles por cada factor
     *                           válido del puesto.
     * @param preguntasPorBloque cantidad máxima de preguntas por bloque según
     *                           configuración vigente.
     */
    private void asignarBloquesDePreguntas(
            Cuestionario cuestionario,
            Map<Long, List<Pregunta>> bancoPorFactor,
            int preguntasPorBloque) {

        List<Pregunta> seleccionadas = new ArrayList<>();
        for (List<Pregunta> preguntasDelFactor : bancoPorFactor.values()) {
            List<Pregunta> copia = new ArrayList<>(preguntasDelFactor);
            Collections.shuffle(copia, random);
            seleccionadas.addAll(copia.subList(0, PREGUNTAS_POR_FACTOR));
        }

        // Mezcla global para intercalar preguntas de distintos factores y competencias.
        Collections.shuffle(seleccionadas, random);

        int numeroBloque = 1;
        for (int i = 0; i < seleccionadas.size(); i += preguntasPorBloque) {
            int fin = Math.min(i + preguntasPorBloque, seleccionadas.size());
            BloquePreguntas bloque = BloquePreguntas.builder()
                    .numeroBloque(numeroBloque++)
                    .completado(false)
                    .build();

            for (int j = i; j < fin; j++) {
                bloque.agregarPregunta(seleccionadas.get(j));
            }
            cuestionario.agregarBloque(bloque);
        }
    }

    /**
     * Genera una clave aleatoria única de 8 caracteres alfanuméricos garantizando
     * al menos una letra y un dígito, sin colisionar con el lote actual ni con la
     * BD.
     *
     * @param clavesEnLote claves ya reservadas en la evaluación en curso (se
     *                     actualiza al éxito).
     * @return clave única de 8 caracteres.
     * @throws IllegalStateException si no logra generarse una clave libre tras los
     *                               reintentos máximos.
     */
    private String generarClaveUnica(Set<String> clavesEnLote) {
        for (int intento = 0; intento < MAX_INTENTOS_CLAVE; intento++) {
            String clave = generarClaveAleatoria();
            if (!clavesEnLote.contains(clave) && !cuestionarioDAO.existeClaveIngreso(clave)) {
                clavesEnLote.add(clave);
                return clave;
            }
        }
        throw new IllegalStateException(
                "No se pudo generar una clave de ingreso única. Intente nuevamente.");
    }

    /**
     * Genera una clave de {@value #LONGITUD_CLAVE} caracteres con al menos una
     * letra
     * mayúscula y un dígito, mezclando las posiciones con {@link SecureRandom}.
     *
     * @return cadena aleatoria de 8 caracteres.
     */
    private String generarClaveAleatoria() {
        List<Character> caracteres = new ArrayList<>(LONGITUD_CLAVE);
        caracteres.add(LETRAS_CLAVE.charAt(random.nextInt(LETRAS_CLAVE.length())));
        caracteres.add(DIGITOS_CLAVE.charAt(random.nextInt(DIGITOS_CLAVE.length())));
        for (int i = 2; i < LONGITUD_CLAVE; i++) {
            caracteres.add(ALFABETO_CLAVE.charAt(random.nextInt(ALFABETO_CLAVE.length())));
        }
        Collections.shuffle(caracteres, random);

        StringBuilder sb = new StringBuilder(LONGITUD_CLAVE);
        for (char c : caracteres) {
            sb.append(c);
        }
        return sb.toString();
    }

     /**
     * Determina el estado visible del cuestionario en tiempo real sin modificar la base de datos:
     * si un cuestionario ACTIVO o EN_PROCESO superó su plazo vigente, informa el estado vencido correspondiente.
     *
     * @param cuestionario cuestionario del candidato con su configuración asociada.
     * @param ahora        fecha y hora actual según el reloj del sistema.
     * @return estado efectivo del cuestionario para mostrar en la interfaz.
     */
    private EstadoCuestionario calcularEstadoEfectivo(Cuestionario cuestionario, LocalDateTime ahora) {
        EstadoCuestionario estado = cuestionario.getEstado();
        ConfiguracionGeneral config = cuestionario.getConfiguracion();
        if (config == null) {
            return estado;
        }

        return switch (estado) {
            case ACTIVO -> cuestionario.getFechaCreacion() != null
                    && superaPlazo(cuestionario.getFechaCreacion(), config.getTiempoMaxActivoMinutos(), ahora)
                            ? EstadoCuestionario.SIN_CONTESTAR
                            : EstadoCuestionario.ACTIVO;
            case EN_PROCESO -> cuestionario.getFechaPrimerIngreso() != null
                    && superaPlazo(cuestionario.getFechaPrimerIngreso(), config.getTiempoMaxEnProcesoMinutos(), ahora)
                            ? EstadoCuestionario.INCOMPLETO
                            : EstadoCuestionario.EN_PROCESO;
            default -> estado;
        };
    }

    /**
     * Verifica si el tiempo transcurrido desde una fecha inicial excede el límite permitido.
     *
     * @param desde      instante de inicio a partir del cual corre el plazo.
     * @param maxMinutos duración máxima permitida en minutos según configuración.
     * @param ahora      fecha y hora actual de referencia.
     * @return {@code true} si el plazo fue superado; {@code false} en caso contrario.
     */
    private static boolean superaPlazo(LocalDateTime desde, int maxMinutos, LocalDateTime ahora) {
        return Duration.between(desde, ahora).compareTo(Duration.ofMinutes(maxMinutos)) > 0;
    }

    private CandidatoBusquedaDTO aCandidatoBusquedaDTO(Candidato candidato, boolean evaluable) {
        return new CandidatoBusquedaDTO(
                candidato.getNro(),
                candidato.getNombre(),
                candidato.getApellido(),
                candidato.getTipoDoc(),
                candidato.getNroDoc(),
                evaluable);
    }

    private EmpresaDTO aEmpresaDTO(Puesto puesto) {
        return new EmpresaDTO(
                puesto.getEmpresa().getId(),
                puesto.getEmpresa().getNombre());
    }

    private PuestoBusquedaDTO aPuestoBusquedaDTO(Puesto puesto) {
        return new PuestoBusquedaDTO(
                puesto.getId(),
                puesto.getNombre(),
                aEmpresaDTO(puesto));
    }

    private EvaluacionGeneradaDTO armarEvaluacionGeneradaDTO(Evaluacion evaluacion) {
        List<CuestionarioGeneradoDTO> cuestionariosDTO = evaluacion.getCuestionarios().stream()
                .map(c -> new CuestionarioGeneradoDTO(
                        c.getId(),
                        c.getClaveIngreso(),
                        aCandidatoBusquedaDTO(c.getCandidato(), false)))
                .toList();

        return new EvaluacionGeneradaDTO(
                evaluacion.getId(),
                evaluacion.getFechaCreacion(),
                aPuestoBusquedaDTO(evaluacion.getPuesto()),
                cuestionariosDTO.size(),
                cuestionariosDTO);
    }

    /**
     * Estructura interna para agrupar filas de {@link DisponibilidadFactor} por
     * competencia
     * manteniendo el orden devuelto por la consulta.
     */
    private static final class AcumuladorCompetencia {
        final Long id;
        final String nombre;
        final Integer puntajeMinimo;
        final List<FactorEvaluacionDTO> factores = new ArrayList<>();

        AcumuladorCompetencia(Long id, String nombre, Integer puntajeMinimo) {
            this.id = id;
            this.nombre = nombre;
            this.puntajeMinimo = puntajeMinimo;
        }
    }
}