
package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.dao.PreguntaDAO;
import com.sorbeterebanado.capital_humano.dao.FactorDAO;
import com.sorbeterebanado.capital_humano.dao.AuditoriaDAO;

import com.sorbeterebanado.capital_humano.domain.Pregunta;
import com.sorbeterebanado.capital_humano.domain.Factor;
import com.sorbeterebanado.capital_humano.domain.Opcion;
import com.sorbeterebanado.capital_humano.domain.BloquePreguntas;
import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.domain.EstadoUsoPregunta;
import com.sorbeterebanado.capital_humano.domain.MotivoFalloPregunta;
import com.sorbeterebanado.capital_humano.domain.Auditoria;
import com.sorbeterebanado.capital_humano.domain.TipoOperacionAuditoria;
import com.sorbeterebanado.capital_humano.domain.EntidadAuditable;

import com.sorbeterebanado.capital_humano.dto.PreguntaBusquedaDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaDetalleDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaAltaDTO;
import com.sorbeterebanado.capital_humano.dto.OpcionPonderadaDTO;
import com.sorbeterebanado.capital_humano.dto.ResultadoCreacionPreguntaDTO;

import com.sorbeterebanado.capital_humano.exception.ValidacionNegocioException;
import com.sorbeterebanado.capital_humano.exception.RecursoNoEncontradoException;
import com.sorbeterebanado.capital_humano.exception.ReglaNegocioException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;
import java.util.Objects;
import java.util.Comparator;

import java.time.LocalDateTime;

@Service
public class GestorPregunta {

    private final PreguntaDAO preguntaDAO;
    private final FactorDAO factorDAO;
    private final AuditoriaDAO auditoriaDAO;

    public GestorPregunta(
            PreguntaDAO preguntaDAO,
            FactorDAO factorDAO,
            AuditoriaDAO auditoriaDAO) {

        this.preguntaDAO = preguntaDAO;
        this.factorDAO = factorDAO;
        this.auditoriaDAO = auditoriaDAO;
    }

    // CU020 - Buscar preguntas

    @Transactional(readOnly = true)
    public List<PreguntaBusquedaDTO> buscarPreguntas(
            String nombreCompetencia,
            String nombreFactor,
            String nombrePregunta,
            List<EstadoUsoPregunta> estadosUso) {

        List<EstadoUsoPregunta> filtrosEstado;

        if (estadosUso == null) {
            filtrosEstado = List.of();
        } else {
            filtrosEstado = estadosUso;
        }

        List<Pregunta> preguntas = preguntaDAO.buscarPreguntas(
                nombreCompetencia,
                nombreFactor,
                nombrePregunta,
                filtrosEstado
        );

        if (preguntas == null || preguntas.isEmpty()) {
            return List.of();
        }

        return armarPreguntasBusquedaDTO(preguntas);
    }

    // Convierte las entidades Pregunta en DTOs de búsqueda

    private List<PreguntaBusquedaDTO> armarPreguntasBusquedaDTO(
            List<Pregunta> preguntas) {

        List<PreguntaBusquedaDTO> resultados = new ArrayList<>();

        for (Pregunta pregunta : preguntas) {

            if (pregunta == null || pregunta.isEliminado()) {
                continue;
            }

            Factor factor = pregunta.getFactor();

            if (factor == null || factor.getCompetencia() == null) {
                throw new IllegalStateException(
                        "La pregunta no tiene un factor o competencia asociado."
                );
            }

            String nombreCompetencia =
                    factor.getCompetencia().getNombre();

            String nombreFactor = factor.getNombre();

            EstadoUsoPregunta estadoUso =
                    calcularEstadoUso(pregunta);

            boolean editable =
                    estadoUso == EstadoUsoPregunta.LIBRE;

            PreguntaBusquedaDTO preguntaDTO =
                    new PreguntaBusquedaDTO(
                            pregunta.getId(),
                            nombreCompetencia,
                            nombreFactor,
                            pregunta.getNombre(),
                            pregunta.getEnunciado(),
                            estadoUso,
                            editable
                    );

            resultados.add(preguntaDTO);
        }

        return resultados;
    }

    // Calcula el estado de uso de una pregunta

    private EstadoUsoPregunta calcularEstadoUso(Pregunta pregunta) {

        List<BloquePreguntas> bloques = pregunta.getBloques();

        if (bloques == null || bloques.isEmpty()) {
            return EstadoUsoPregunta.LIBRE;
        }

        boolean tieneCuestionarioEnCurso = false;

        for (BloquePreguntas bloque : bloques) {

            if (bloque == null || bloque.getCuestionario() == null) {
                continue;
            }

            Cuestionario cuestionario = bloque.getCuestionario();

            EstadoCuestionario estado = cuestionario.getEstado();

            if (estado == EstadoCuestionario.ACTIVO ||
                    estado == EstadoCuestionario.EN_PROCESO) {

                tieneCuestionarioEnCurso = true;
                break;
            }
        }

        if (tieneCuestionarioEnCurso) {
            return EstadoUsoPregunta.EN_CURSO;
        }

        return EstadoUsoPregunta.BLOQUEADA;
    }
    
    //Consultar detalle de una pregunta

    @Transactional(readOnly = true)
    public PreguntaDetalleDTO buscarPorId(int id) {

        if (id <= 0) {
            throw new ValidacionNegocioException(
                    "El codigo de pregunta no es valido."
            );
        }

        Pregunta pregunta = preguntaDAO.buscarPorId(id);

        if (pregunta == null || pregunta.isEliminado()) {
            throw new RecursoNoEncontradoException(
                    "No se encontro la pregunta solicitada."
            );
        }

        return armarPreguntaDetalleDTO(pregunta);
    }

    // Convierte una entidad Pregunta en PreguntaDetalleDTO

    private PreguntaDetalleDTO armarPreguntaDetalleDTO(
            Pregunta pregunta) {

        Factor factor = pregunta.getFactor();

        if (factor == null || factor.getCompetencia() == null) {
            throw new IllegalStateException(
                    "La pregunta no tiene un factor o competencia asociado."
            );
        }

        List<OpcionPonderadaDTO> opcionesDTO = new ArrayList<>();

        if (pregunta.getOpciones() != null) {

            for (Opcion opcion : pregunta.getOpciones()) {

                if (opcion == null) {
                    continue;
                }

                OpcionPonderadaDTO opcionDTO =
                        new OpcionPonderadaDTO(
                                opcion.getOrdenVisualizacion(),
                                opcion.getDescripcion(),
                                opcion.getPonderacion()
                        );

                opcionesDTO.add(opcionDTO);
            }
        }

        opcionesDTO.sort(
                Comparator.comparing(OpcionPonderadaDTO::orden)
        );

        EstadoUsoPregunta estadoUso =
                calcularEstadoUso(pregunta);

        boolean editable =
                estadoUso == EstadoUsoPregunta.LIBRE;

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
                editable,
                opcionesDTO
        );
    }
    
    //Validar datos para el alta de una pregunta

    private void validarDatosAlta(PreguntaAltaDTO datos) {

        List<String> errores = new ArrayList<>();

        if (datos == null) {
            throw new ValidacionNegocioException(
                    "Los datos de la pregunta son obligatorios."
            );
        }

        if (datos.factorId() == null || datos.factorId() <= 0) {
            errores.add("Debe seleccionar un factor valido.");
        }

        if (datos.nombre() == null || datos.nombre().isBlank()) {
            errores.add("El nombre de la pregunta es obligatorio.");
        }

        if (datos.enunciado() == null || datos.enunciado().isBlank()) {
            errores.add("El enunciado de la pregunta es obligatorio.");
        }

        if (datos.opciones() == null || datos.opciones().size() < 2) {
            errores.add("La pregunta debe tener al menos dos opciones.");
        } else {

            Set<Integer> ordenes = new HashSet<>();
            int totalPonderaciones = 0;
            boolean ponderacionesValidas = true;

            for (OpcionPonderadaDTO opcion : datos.opciones()) {

                if (opcion == null) {
                    errores.add("Existe una opcion sin datos.");
                    ponderacionesValidas = false;
                    continue;
                }

                if (opcion.orden() == null || opcion.orden() < 1) {
                    errores.add("El orden de las opciones debe ser mayor a cero.");
                } else if (!ordenes.add(opcion.orden())) {
                    errores.add("No puede haber dos opciones con el mismo orden.");
                }

                if (opcion.descripcion() == null ||
                        opcion.descripcion().isBlank()) {
                    errores.add("Todas las opciones deben tener una descripcion.");
                }

                if (opcion.ponderacion() == null) {

                    errores.add("Todas las opciones deben tener una ponderacion.");
                    ponderacionesValidas = false;

                } else if (opcion.ponderacion() < 0 ||
                        opcion.ponderacion() > 10) {

                    errores.add("Las ponderaciones deben estar entre 0 y 10.");
                    ponderacionesValidas = false;

                } else {
                    totalPonderaciones += opcion.ponderacion();
                }
            }

            if (ponderacionesValidas && totalPonderaciones != 10) {
                errores.add("La suma de las ponderaciones debe ser exactamente 10.");
            }
        }

        if (!errores.isEmpty()) {
            throw new ValidacionNegocioException(
                    "Los datos de la pregunta no son validos.",
                    errores
            );
        }
    }

    // Validar preguntas duplicadas dentro de un factor

    private MotivoFalloPregunta validarDuplicados(
            PreguntaAltaDTO pregunta,
            List<Pregunta> preguntasExistentes) {

        if (preguntasExistentes == null || pregunta == null) {
            return null;
        }

        boolean nombreDuplicado = false;
        boolean enunciadoDuplicado = false;

        for (Pregunta existente : preguntasExistentes) {

            if (existente == null || existente.isEliminado()) {
                continue;
            }

            if (existente.getFactor() == null ||
                    !Objects.equals(
                            existente.getFactor().getId(),
                            pregunta.factorId())) {
                continue;
            }

            if (normalizar(existente.getNombre()).equals(
                    normalizar(pregunta.nombre()))) {

                nombreDuplicado = true;
            }

            if (normalizar(existente.getEnunciado()).equals(
                    normalizar(pregunta.enunciado()))) {

                enunciadoDuplicado = true;
            }
        }

        if (nombreDuplicado && enunciadoDuplicado) {
            return MotivoFalloPregunta.NOMBRE_Y_ENUNCIADO_DUPLICADOS;
        }

        if (nombreDuplicado) {
            return MotivoFalloPregunta.NOMBRE_DUPLICADO;
        }

        if (enunciadoDuplicado) {
            return MotivoFalloPregunta.ENUNCIADO_DUPLICADO;
        }

        return null;
    }

    // Normaliza los textos para comparar nombres y enunciados

    private String normalizar(String texto) {

        if (texto == null) {
            return "";
        }

        return texto.trim().toLowerCase(Locale.ROOT);
    }
    
    // CU021 - Registrar una pregunta

    @Transactional
    public ResultadoCreacionPreguntaDTO registrar(
            PreguntaAltaDTO datos,
            String usuarioIdLdap) {
        // Comprobar que se haya identificado al usuario.

        if (usuarioIdLdap == null || usuarioIdLdap.isBlank()) {
            throw new ValidacionNegocioException(
                    "No se pudo identificar al usuario que realiza el alta."
            );
        }

        // 1. Validar los datos recibidos.
        validarDatosAlta(datos);

        // 2. Buscar el factor seleccionado.
        int factorId = Math.toIntExact(datos.factorId());

        Factor factor = factorDAO.buscarPorId(factorId);

        if (factor == null || factor.isEliminado()) {
            throw new RecursoNoEncontradoException(
                    "No se encontro el factor seleccionado."
            );
        }

        // 3. Buscar las preguntas existentes del factor.
        List<Pregunta> preguntasExistentes =
                preguntaDAO.buscarPorFactor(factorId);

        // 4. Comprobar si existen duplicados.
        MotivoFalloPregunta motivo =
                validarDuplicados(datos, preguntasExistentes);

        if (motivo != null) {
            return new ResultadoCreacionPreguntaDTO(
                    false,
                    0,
                    motivo
            );
        }

        // 5. Construir la nueva pregunta.
        Pregunta nuevaPregunta = Pregunta.builder()
                .nombre(datos.nombre().trim())
                .enunciado(datos.enunciado().trim())
                .descripcion(datos.descripcion())
                .factor(factor)
                .build();

        // 6. Agregar las opciones a la pregunta.
        for (OpcionPonderadaDTO opcion : datos.opciones()) {

            nuevaPregunta.agregarOpcion(
                    opcion.orden(),
                    opcion.descripcion().trim(),
                    opcion.ponderacion()
            );
        }

        // 7. Guardar la pregunta.
        boolean insertada = preguntaDAO.insertar(nuevaPregunta);

        if (!insertada) {
            throw new ReglaNegocioException(
                    "ERROR_ALTA_PREGUNTA",
                    "No se pudo registrar la pregunta."
            );
        }

        // 8. Comprobar que se haya generado el identificador.
        if (nuevaPregunta.getId() == null) {
            throw new ReglaNegocioException(
                    "ERROR_ID_PREGUNTA",
                    "No se pudo obtener el codigo generado."
            );
        }


        // 9. Crear el registro de auditoría.

        Auditoria auditoria = Auditoria.builder()
                .fechaHora(LocalDateTime.now())
                .usuarioIdLdap(usuarioIdLdap)
                .operacion(TipoOperacionAuditoria.ALTA)
                .entidadAfectada(EntidadAuditable.PREGUNTA)
                .codigoEntidadAfectada(nuevaPregunta.getId())
                .build();

        // 10. Guardar la auditoría.

        boolean auditoriaInsertada = auditoriaDAO.insertar(auditoria);

        if (!auditoriaInsertada) {
            throw new ReglaNegocioException(
                    "ERROR_AUDITORIA",
                    "No se pudo registrar la auditoria del alta de la pregunta."
            );
        }

        // 11. Devolver el resultado del alta.

        return new ResultadoCreacionPreguntaDTO(
                true,
                Math.toIntExact(nuevaPregunta.getId()),
                null
        );

    }
    
    // Dar de baja una pregunta

    @Transactional
    public boolean eliminar(int id, String usuarioIdLdap) {

        // 1. Validar los datos recibidos.

        if (id <= 0) {
            throw new ValidacionNegocioException(
                    "El codigo de pregunta no es valido."
            );
        }

        if (usuarioIdLdap == null || usuarioIdLdap.isBlank()) {
            throw new ValidacionNegocioException(
                    "No se pudo identificar al usuario que realiza la baja."
            );
        }

        // 2. Buscar la pregunta.

        Pregunta pregunta = preguntaDAO.buscarPorId(id);

        if (pregunta == null || pregunta.isEliminado()) {
            throw new RecursoNoEncontradoException(
                    "No se encontro la pregunta solicitada."
            );
        }

        // 3. Comprobar que la pregunta pueda eliminarse.

        EstadoUsoPregunta estadoUso = calcularEstadoUso(pregunta);

        if (estadoUso != EstadoUsoPregunta.LIBRE) {
            throw new ReglaNegocioException(
                    "PREGUNTA_NO_ELIMINABLE",
                    "La pregunta esta en uso o posee historial en evaluaciones y no puede eliminarse."
            );
        }

        // 4. Realizar la baja logica.

        boolean eliminada = preguntaDAO.borrar(id);

        if (!eliminada) {
            throw new ReglaNegocioException(
                    "ERROR_BAJA_PREGUNTA",
                    "No se pudo eliminar la pregunta."
            );
        }

        // 5. Crear el registro de auditoria.

        Auditoria auditoria = Auditoria.builder()
                .fechaHora(LocalDateTime.now())
                .usuarioIdLdap(usuarioIdLdap)
                .operacion(TipoOperacionAuditoria.BAJA)
                .entidadAfectada(EntidadAuditable.PREGUNTA)
                .codigoEntidadAfectada(pregunta.getId())
                .build();

        // 6. Guardar la auditoria.

        boolean auditoriaInsertada = auditoriaDAO.insertar(auditoria);

        if (!auditoriaInsertada) {
            throw new ReglaNegocioException(
                    "ERROR_AUDITORIA",
                    "No se pudo registrar la auditoria de la baja de la pregunta."
            );
        }

        // 7. Confirmar la operacion.

        return true;
    }


}
