package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.Auditoria;
import com.sorbeterebanado.capital_humano.domain.Consultor;
import com.sorbeterebanado.capital_humano.domain.EntidadAuditable;
import com.sorbeterebanado.capital_humano.domain.EstadoUsoPregunta;
import com.sorbeterebanado.capital_humano.domain.Factor;
import com.sorbeterebanado.capital_humano.domain.MotivoFalloPregunta;
import com.sorbeterebanado.capital_humano.domain.Pregunta;
import com.sorbeterebanado.capital_humano.domain.TipoOperacionAuditoria;
import com.sorbeterebanado.capital_humano.dto.CompetenciaCatalogoDTO;
import com.sorbeterebanado.capital_humano.dto.FactorCatalogoDTO;
import com.sorbeterebanado.capital_humano.dto.OpcionPonderadaDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaAltaDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaBusquedaDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaDetalleDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaModificacionDTO;
import com.sorbeterebanado.capital_humano.exception.RecursoNoEncontradoException;
import com.sorbeterebanado.capital_humano.exception.ReglaNegocioException;
import com.sorbeterebanado.capital_humano.exception.ValidacionNegocioException;
import com.sorbeterebanado.capital_humano.repository.dao.AuditoriaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.CompetenciaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.ConsultorDAO;
import com.sorbeterebanado.capital_humano.repository.dao.FactorDAO;
import com.sorbeterebanado.capital_humano.repository.dao.PreguntaDAO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sorbeterebanado.capital_humano.domain.Competencia;
import com.sorbeterebanado.capital_humano.dto.OpcionPonderadaGeneracionIAResponseDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaGeneracionIARequestDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaGeneracionIAResponseDTO;
import com.sorbeterebanado.capital_humano.exception.ServicioIAException;
import com.sorbeterebanado.capital_humano.integration.ia.IGeneradorPreguntasIA;

import jakarta.validation.Validator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Servicio de gestión del banco de preguntas y sus catálogos asociados:
 * consulta, alta, modificación y baja lógica con registro de auditoría.
 */
@Service
public class GestorPregunta {

    private static final int SUMA_PONDERACIONES_REQUERIDA = 10;

    private final PreguntaDAO preguntaDAO;
    private final FactorDAO factorDAO;
    private final CompetenciaDAO competenciaDAO;
    private final ConsultorDAO consultorDAO;
    private final AuditoriaDAO auditoriaDAO;
    private final IGeneradorPreguntasIA generadorPreguntasIA;
    private final Validator validator;

    public GestorPregunta(
            PreguntaDAO preguntaDAO,
            FactorDAO factorDAO,
            CompetenciaDAO competenciaDAO,
            ConsultorDAO consultorDAO,
            AuditoriaDAO auditoriaDAO,
            IGeneradorPreguntasIA generadorPreguntasIA,
            Validator validator) {

        this.preguntaDAO = preguntaDAO;
        this.factorDAO = factorDAO;
        this.competenciaDAO = competenciaDAO;
        this.consultorDAO = consultorDAO;
        this.auditoriaDAO = auditoriaDAO;
        this.generadorPreguntasIA = generadorPreguntasIA;
        this.validator = validator;
    }

    /**
     * Lista todas las competencias activas ordenadas alfabéticamente.
     *
     * @return competencias activas para selección.
     */
    @Transactional(readOnly = true)
    public List<CompetenciaCatalogoDTO> listarCompetencias() {
        return competenciaDAO.buscarTodos().stream()
                .map(c -> new CompetenciaCatalogoDTO(c.getId(), c.getNombre()))
                .toList();
    }

    /**
     * Lista los factores activos pertenecientes a una competencia, ordenados
     * por número de orden.
     *
     * @param competenciaId identificador de la competencia activa.
     * @return factores activos de la competencia.
     * @throws ValidacionNegocioException   si el identificador es nulo o no
     *                                      positivo.
     * @throws RecursoNoEncontradoException si la competencia no existe o fue dada
     *                                      de baja.
     */
    @Transactional(readOnly = true)
    public List<FactorCatalogoDTO> listarFactoresPorCompetencia(Long competenciaId) {
        if (competenciaId == null || competenciaId <= 0) {
            throw new ValidacionNegocioException("El código de competencia debe ser mayor a cero.");
        }
        if (competenciaDAO.buscarPorId(competenciaId) == null) {
            throw new RecursoNoEncontradoException("No se encontró la competencia seleccionada.");
        }
        return factorDAO.buscarPorCompetencia(competenciaId).stream()
                .map(f -> new FactorCatalogoDTO(f.getId(), competenciaId, f.getNombre()))
                .toList();
    }

    /**
     * Busca preguntas activas aplicando filtros opcionales de texto parcial
     * (sin distinguir mayúsculas) y estado de uso.
     *
     * @param nombreCompetencia texto contenido en el nombre de la competencia; nulo
     *                          o vacío no filtra.
     * @param nombreFactor      texto contenido en el nombre del factor; nulo o
     *                          vacío no filtra.
     * @param nombrePregunta    texto contenido en el nombre de la pregunta; nulo o
     *                          vacío no filtra.
     * @param estadosUso        estados de uso a incluir; nulo o vacío no filtra.
     * @return preguntas que cumplen los criterios junto con su estado de
     *         disponibilidad.
     */
    @Transactional(readOnly = true)
    public List<PreguntaBusquedaDTO> buscarPreguntas(
            String nombreCompetencia,
            String nombreFactor,
            String nombrePregunta,
            Set<EstadoUsoPregunta> estadosUso) {

        Set<EstadoUsoPregunta> filtrosEstado = estadosUso == null ? Set.of() : estadosUso;
        Set<Pregunta> preguntas = preguntaDAO.buscarPreguntas(
                nombreCompetencia,
                nombreFactor,
                nombrePregunta,
                filtrosEstado);

        if (preguntas == null || preguntas.isEmpty()) {
            return List.of();
        }

        List<Long> idsPreguntas = preguntas.stream()
                .map(Pregunta::getId)
                .filter(Objects::nonNull)
                .toList();

        Map<Long, EstadoUsoPregunta> estadosPorId = preguntaDAO.calcularEstadosUso(idsPreguntas);
        List<PreguntaBusquedaDTO> resultados = new ArrayList<>(preguntas.size());

        for (Pregunta pregunta : preguntas) {
            Factor factor = pregunta.getFactor();
            if (factor == null || factor.getCompetencia() == null) {
                throw new IllegalStateException("La pregunta no tiene un factor o competencia asociado.");
            }

            EstadoUsoPregunta estadoUso = estadosPorId.getOrDefault(pregunta.getId(), EstadoUsoPregunta.LIBRE);
            boolean editable = estadoUso == EstadoUsoPregunta.LIBRE;

            resultados.add(new PreguntaBusquedaDTO(
                    pregunta.getId(),
                    factor.getCompetencia().getNombre(),
                    factor.getNombre(),
                    pregunta.getNombre(),
                    pregunta.getEnunciado(),
                    estadoUso,
                    editable));
        }

        return resultados;
    }

    /**
     * Obtiene el detalle completo de una pregunta activa, incluyendo sus opciones
     * ponderadas y su estado de disponibilidad.
     *
     * @param id identificador de la pregunta.
     * @return detalle completo de la pregunta.
     * @throws ValidacionNegocioException   si el identificador es nulo o no
     *                                      positivo.
     * @throws RecursoNoEncontradoException si la pregunta no existe o fue dada de
     *                                      baja.
     */
    @Transactional(readOnly = true)
    public PreguntaDetalleDTO buscarPorId(Long id) {
        validarIdPregunta(id);

        Pregunta pregunta = preguntaDAO.buscarPorId(id);
        if (pregunta == null || pregunta.isEliminado()) {
            throw new RecursoNoEncontradoException("No se encontró la pregunta solicitada.");
        }

        EstadoUsoPregunta estadoUso = preguntaDAO.estadoUso(pregunta.getId());
        return armarPreguntaDetalleDTO(pregunta, estadoUso);
    }

    /**
     * Genera una propuesta de pregunta mediante inteligencia artificial
     * para la competencia y el factor seleccionados, sin persistirla.
     *
     * @param datos         datos de la solicitud de generación.
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @return propuesta de pregunta con sus opciones ponderadas.
     * @throws ValidacionNegocioException   si los datos de entrada son inválidos
     *                                      o el factor no pertenece a la
     *                                      competencia seleccionada.
     * @throws RecursoNoEncontradoException si el consultor, la competencia
     *                                      o el factor no existen o fueron dados de
     *                                      baja.
     * @throws ServicioIAException          si falla la generación o la pregunta
     *                                      generada incumple las validaciones del
     *                                      sistema.
     */
    public PreguntaGeneracionIAResponseDTO generarPreguntaIA(
            PreguntaGeneracionIARequestDTO datos,
            String usuarioIdLdap) {

        validarConsultor(usuarioIdLdap);

        if (datos == null
                || datos.competenciaId() == null
                || datos.competenciaId() <= 0
                || datos.factorId() == null
                || datos.factorId() <= 0) {

            throw new ValidacionNegocioException(
                    "Debe seleccionar una competencia y un factor válidos.");
        }

        Competencia competencia = competenciaDAO.buscarPorId(
                datos.competenciaId());

        if (competencia == null || competencia.isEliminado()) {
            throw new RecursoNoEncontradoException(
                    "No se encontró la competencia seleccionada.");
        }

        Factor factor = factorDAO.buscarPorId(datos.factorId());

        if (factor == null
                || factor.isEliminado()
                || factor.getCompetencia() == null
                || factor.getCompetencia().isEliminado()) {

            throw new RecursoNoEncontradoException(
                    "No se encontró el factor seleccionado.");
        }

        if (!Objects.equals(
                factor.getCompetencia().getId(),
                competencia.getId())) {

            throw new ValidacionNegocioException(
                    "El factor no pertenece a la competencia seleccionada.");
        }

        PreguntaAltaDTO preguntaGenerada = generadorPreguntasIA.generarPregunta(competencia, factor);

        validarPreguntaGenerada(preguntaGenerada);

        List<OpcionPonderadaGeneracionIAResponseDTO> opciones = preguntaGenerada.opciones().stream()
                .map(o -> new OpcionPonderadaGeneracionIAResponseDTO(
                        o.orden(),
                        o.descripcion(),
                        o.ponderacion()))
                .toList();

        return new PreguntaGeneracionIAResponseDTO(
                competencia.getId(),
                factor.getId(),
                preguntaGenerada.nombre(),
                preguntaGenerada.enunciado(),
                preguntaGenerada.descripcion(),
                opciones);
    }

    /**
     * Registra una nueva pregunta activa con sus opciones ponderadas y genera el
     * registro de auditoría de alta.
     *
     * @param datos         datos validados de la nueva pregunta y sus opciones.
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @return detalle de la pregunta recién registrada.
     * @throws ValidacionNegocioException   si el consultor no fue informado o las
     *                                      opciones incumplen reglas de
     *                                      suma/unicidad.
     * @throws RecursoNoEncontradoException si el consultor, el factor o su
     *                                      competencia no existen o están dados de
     *                                      baja.
     * @throws ReglaNegocioException        si ya existe una pregunta activa con el
     *                                      mismo nombre o enunciado en el factor.
     */
    @Transactional
    public PreguntaDetalleDTO registrar(PreguntaAltaDTO datos, String usuarioIdLdap) {
        String ldapConsultor = validarConsultor(usuarioIdLdap);
        validarReglasOpciones(datos.opciones());

        Factor factor = factorDAO.buscarPorId(datos.factorId());
        if (factor == null || factor.isEliminado()
                || factor.getCompetencia() == null || factor.getCompetencia().isEliminado()) {
            throw new RecursoNoEncontradoException("No se encontró el factor seleccionado.");
        }

        validarSinDuplicadosEnFactor(factor.getId(), datos.nombre(), datos.enunciado(), null);

        Pregunta nuevaPregunta = Pregunta.builder()
                .nombre(datos.nombre().trim())
                .enunciado(datos.enunciado().trim())
                .descripcion(normalizarDescripcion(datos.descripcion()))
                .factor(factor)
                .build();

        for (OpcionPonderadaDTO opcion : datos.opciones()) {
            nuevaPregunta.agregarOpcion(
                    opcion.orden(),
                    opcion.descripcion().trim(),
                    opcion.ponderacion());
        }

        if (!preguntaDAO.insertar(nuevaPregunta) || nuevaPregunta.getId() == null) {
            throw new IllegalStateException("No se pudo registrar la pregunta.");
        }

        registrarAuditoria(ldapConsultor, TipoOperacionAuditoria.ALTA, nuevaPregunta.getId());

        return armarPreguntaDetalleDTO(nuevaPregunta, EstadoUsoPregunta.LIBRE);
    }

    /**
     * Modifica los datos editables y opciones de una pregunta libre y registra la
     * auditoría de modificación.
     *
     * @param id            identificador de la pregunta a modificar.
     * @param datos         nuevos valores validados para la pregunta y sus
     *                      opciones.
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @return detalle actualizado de la pregunta.
     * @throws ValidacionNegocioException   si el consultor o el identificador son
     *                                      inválidos, o fallan las reglas de
     *                                      opciones.
     * @throws RecursoNoEncontradoException si el consultor o la pregunta no existen
     *                                      o están dados de baja.
     * @throws ReglaNegocioException        si la pregunta no está libre o colisiona
     *                                      en nombre/enunciado dentro del factor.
     */
    @Transactional
    public PreguntaDetalleDTO modificar(Long id, PreguntaModificacionDTO datos, String usuarioIdLdap) {
        String ldapConsultor = validarConsultor(usuarioIdLdap);
        validarIdPregunta(id);
        validarReglasOpciones(datos.opciones());

        Pregunta pregunta = preguntaDAO.buscarPorId(id);
        if (pregunta == null || pregunta.isEliminado()) {
            throw new RecursoNoEncontradoException("No se encontró la pregunta solicitada.");
        }
        if (pregunta.getFactor() == null || pregunta.getFactor().getCompetencia() == null) {
            throw new IllegalStateException("La pregunta no tiene un factor o competencia asociado.");
        }

        EstadoUsoPregunta estadoUso = preguntaDAO.estadoUso(pregunta.getId());
        if (estadoUso != EstadoUsoPregunta.LIBRE) {
            throw new ReglaNegocioException(
                    "PREGUNTA_NO_MODIFICABLE",
                    "La pregunta está en uso o posee historial en evaluaciones y no puede modificarse.");
        }

        validarSinDuplicadosEnFactor(
                pregunta.getFactor().getId(),
                datos.nombre(),
                datos.enunciado(),
                pregunta.getId());

        pregunta.limpiarOpciones();
        for (OpcionPonderadaDTO opcionDTO : datos.opciones()) {
            pregunta.agregarOpcion(
                    opcionDTO.orden(),
                    opcionDTO.descripcion().trim(),
                    opcionDTO.ponderacion());
        }

        pregunta.setNombre(datos.nombre().trim());
        pregunta.setEnunciado(datos.enunciado().trim());
        pregunta.setDescripcion(normalizarDescripcion(datos.descripcion()));

        if (!preguntaDAO.actualizar(pregunta)) {
            throw new IllegalStateException("No se pudo modificar la pregunta.");
        }

        registrarAuditoria(ldapConsultor, TipoOperacionAuditoria.MODIFICACION, pregunta.getId());

        return armarPreguntaDetalleDTO(pregunta, EstadoUsoPregunta.LIBRE);
    }

    /**
     * Da de baja lógicamente una pregunta que no fue utilizada en ningún
     * cuestionario y registra la auditoría de baja.
     *
     * @param id            identificador de la pregunta a eliminar.
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @throws ValidacionNegocioException   si el consultor o el identificador son
     *                                      inválidos.
     * @throws RecursoNoEncontradoException si el consultor o la pregunta no existen
     *                                      o ya fueron dados de baja.
     * @throws ReglaNegocioException        si la pregunta está en uso o posee
     *                                      historial en evaluaciones.
     */
    @Transactional
    public void eliminar(Long id, String usuarioIdLdap) {
        String ldapConsultor = validarConsultor(usuarioIdLdap);
        validarIdPregunta(id);

        Pregunta pregunta = preguntaDAO.buscarPorId(id);
        if (pregunta == null || pregunta.isEliminado()) {
            throw new RecursoNoEncontradoException("No se encontró la pregunta solicitada.");
        }

        EstadoUsoPregunta estadoUso = preguntaDAO.estadoUso(pregunta.getId());
        if (estadoUso != EstadoUsoPregunta.LIBRE) {
            throw new ReglaNegocioException(
                    "PREGUNTA_NO_ELIMINABLE",
                    "La pregunta está en uso o posee historial en evaluaciones y no puede eliminarse.");
        }

        if (!preguntaDAO.borrar(id)) {
            throw new IllegalStateException("No se pudo eliminar la pregunta.");
        }

        registrarAuditoria(ldapConsultor, TipoOperacionAuditoria.BAJA, pregunta.getId());
    }

    private String validarConsultor(String usuarioIdLdap) {
        if (usuarioIdLdap == null || usuarioIdLdap.isBlank()) {
            throw new ValidacionNegocioException("No se pudo identificar al consultor autenticado.");
        }
        String ldapNormalizado = usuarioIdLdap.trim().toUpperCase(Locale.ROOT);
        Consultor consultor = consultorDAO.buscarPorIdLdap(ldapNormalizado);
        if (consultor == null) {
            throw new RecursoNoEncontradoException("No se encontró el consultor autenticado.");
        }
        return consultor.getUsuarioIdLdap();
    }

    private void validarIdPregunta(Long id) {
        if (id == null || id <= 0) {
            throw new ValidacionNegocioException("El código de pregunta debe ser mayor a cero.");
        }
    }

    /**
     * Verifica que la pregunta generada mediante inteligencia artificial
     * cumpla las restricciones de los DTOs y las reglas de negocio del alta.
     *
     * @param pregunta datos de la pregunta generada.
     * @throws ServicioIAException si la pregunta generada es inválida.
     */
    private void validarPreguntaGenerada(PreguntaAltaDTO pregunta) {

        if (pregunta == null || !validator.validate(pregunta).isEmpty()) {

            throw new ServicioIAException(
                    "La pregunta generada por IA no cumple las condiciones requeridas. "
                            + "Intente generar una nueva pregunta.");
        }

        try {
            validarReglasOpciones(pregunta.opciones());

            validarSinDuplicadosEnFactor(
                    pregunta.factorId(),
                    pregunta.nombre(),
                    pregunta.enunciado(),
                    null);

        } catch (ValidacionNegocioException | ReglaNegocioException ex) {

            throw new ServicioIAException(
                    "La pregunta generada por IA no es válida. "
                            + ex.getMessage());
        }
    }

    /**
     * Valida las reglas de negocio entre opciones que Bean Validation por campo no
     * cubre: órdenes sin repetir, textos de opción únicos y suma total igual a 10.
     */
    private void validarReglasOpciones(List<OpcionPonderadaDTO> opciones) {
        List<String> errores = new ArrayList<>();
        Set<Integer> ordenes = new HashSet<>();
        Set<String> descripciones = new HashSet<>();
        boolean hayOrdenDuplicado = false;
        boolean hayDescripcionDuplicada = false;
        int totalPonderaciones = 0;

        for (OpcionPonderadaDTO opcion : opciones) {
            if (!ordenes.add(opcion.orden())) {
                hayOrdenDuplicado = true;
            }
            if (!descripciones.add(normalizar(opcion.descripcion()))) {
                hayDescripcionDuplicada = true;
            }
            totalPonderaciones += opcion.ponderacion();
        }

        if (hayOrdenDuplicado) {
            errores.add("No puede haber dos opciones con el mismo orden.");
        }
        if (hayDescripcionDuplicada) {
            errores.add("Existen opciones de respuesta repetidas. Cada opción debe ser única.");
        }
        if (totalPonderaciones != SUMA_PONDERACIONES_REQUERIDA) {
            errores.add("La suma de las ponderaciones debe ser exactamente 10.");
        }

        if (!errores.isEmpty()) {
            throw new ValidacionNegocioException(errores.getFirst(), errores);
        }
    }

    private void validarSinDuplicadosEnFactor(
            Long factorId,
            String nombre,
            String enunciado,
            Long excluirPreguntaId) {

        String nombreNormalizado = normalizar(nombre);
        String enunciadoNormalizado = normalizar(enunciado);
        Set<Pregunta> preguntasExistentes = preguntaDAO.buscarPorFactor(factorId);

        boolean nombreDuplicado = false;
        boolean enunciadoDuplicado = false;

        for (Pregunta existente : preguntasExistentes) {
            if (existente == null || existente.isEliminado()) {
                continue;
            }
            if (excluirPreguntaId != null && Objects.equals(existente.getId(), excluirPreguntaId)) {
                continue;
            }
            if (normalizar(existente.getNombre()).equals(nombreNormalizado)) {
                nombreDuplicado = true;
            }
            if (normalizar(existente.getEnunciado()).equals(enunciadoNormalizado)) {
                enunciadoDuplicado = true;
            }
        }

        MotivoFalloPregunta motivo = null;
        if (nombreDuplicado && enunciadoDuplicado) {
            motivo = MotivoFalloPregunta.NOMBRE_Y_ENUNCIADO_DUPLICADOS;
        } else if (nombreDuplicado) {
            motivo = MotivoFalloPregunta.NOMBRE_DUPLICADO;
        } else if (enunciadoDuplicado) {
            motivo = MotivoFalloPregunta.ENUNCIADO_DUPLICADO;
        }

        if (motivo != null) {
            String mensaje = switch (motivo) {
                case NOMBRE_Y_ENUNCIADO_DUPLICADOS ->
                    "Ya existe una pregunta con ese nombre y ese enunciado para la competencia y el factor seleccionados.";
                case NOMBRE_DUPLICADO ->
                    "Ya existe una pregunta con ese nombre para la competencia y el factor seleccionados.";
                case ENUNCIADO_DUPLICADO ->
                    "Ya existe una pregunta con ese enunciado para la competencia y el factor seleccionados.";
            };
            throw new ReglaNegocioException(motivo.name(), mensaje);
        }
    }

    private void registrarAuditoria(
            String usuarioIdLdap,
            TipoOperacionAuditoria operacion,
            Long codigoPregunta) {

        Auditoria auditoria = Auditoria.builder()
                .fechaHora(LocalDateTime.now())
                .usuarioIdLdap(usuarioIdLdap)
                .operacion(operacion)
                .entidadAfectada(EntidadAuditable.PREGUNTA)
                .codigoEntidadAfectada(codigoPregunta)
                .build();

        if (!auditoriaDAO.insertar(auditoria)) {
            throw new IllegalStateException("No se pudo registrar la auditoría de la operación.");
        }
    }

    private PreguntaDetalleDTO armarPreguntaDetalleDTO(Pregunta pregunta, EstadoUsoPregunta estadoUso) {
        Factor factor = pregunta.getFactor();
        if (factor == null || factor.getCompetencia() == null) {
            throw new IllegalStateException("La pregunta no tiene un factor o competencia asociado.");
        }

        List<OpcionPonderadaDTO> opcionesDTO = pregunta.getOpciones() == null
                ? List.of()
                : pregunta.getOpciones().stream()
                        .filter(Objects::nonNull)
                        .map(o -> new OpcionPonderadaDTO(
                                o.getOrdenVisualizacion(),
                                o.getDescripcion(),
                                o.getPonderacion()))
                        .sorted(Comparator.comparing(OpcionPonderadaDTO::orden))
                        .toList();

        return new PreguntaDetalleDTO(
                pregunta.getId(),
                factor.getCompetencia().getId(),
                factor.getCompetencia().getNombre(),
                factor.getId(),
                factor.getNombre(),
                pregunta.getNombre(),
                pregunta.getEnunciado(),
                pregunta.getDescripcion(),
                estadoUso,
                estadoUso == EstadoUsoPregunta.LIBRE,
                opcionesDTO);
    }

    private String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private String normalizarDescripcion(String descripcion) {
        if (descripcion == null || descripcion.isBlank()) {
            return null;
        }
        return descripcion.trim();
    }
}