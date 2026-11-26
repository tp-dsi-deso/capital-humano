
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
import com.sorbeterebanado.capital_humano.dto.PreguntaModificacionDTO;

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
    
    // Registrar una pregunta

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

    // Modificar una pregunta

    @Transactional
    public boolean modificar(int id, PreguntaModificacionDTO datos, String usuarioIdLdap) {

        // 1. validar al usuario
        
        if (usuarioIdLdap == null || usuarioIdLdap.isBlank()) {
            throw new ValidacionNegocioException(
                "No se pudo identificar al usuario que realiza la modificacion."
            );
        }

        // 2. Validar los datos recibidos.

        if (id <= 0) {
            throw new ValidacionNegocioException(
                    "El codigo de pregunta no es valido."
            );
        }

        if (datos == null) {
            throw new ValidacionNegocioException(
                    "Los datos de modificacion son obligatorios."
            );
        }

        // 3. Buscar la pregunta.

        Pregunta pregunta = preguntaDAO.buscarPorId(id);

        if (pregunta == null || pregunta.isEliminado()) {
            throw new RecursoNoEncontradoException(
                    "No se encontro la pregunta solicitada."
            );
        }

        if (pregunta.getFactor() == null) {
            throw new IllegalStateException(
                    "La pregunta no tiene un factor asociado."
            );
        }

        // 4. Comprobar que la pregunta pueda modificarse.

        EstadoUsoPregunta estadoUso = calcularEstadoUso(pregunta);

        if (estadoUso != EstadoUsoPregunta.LIBRE) {
            throw new ReglaNegocioException(
                    "PREGUNTA_NO_MODIFICABLE",
                    "La pregunta esta en uso o posee historial en evaluaciones y no puede modificarse."
            );
        }

        // 5. Validar los datos de modificacion.

        validarDatosModificacion(datos, pregunta);

        // 6. Buscar las preguntas existentes del mismo factor.

        int factorId = Math.toIntExact(pregunta.getFactor().getId());

        List<Pregunta> preguntasExistentes =
                preguntaDAO.buscarPorFactor(factorId);

        // 7. Comprobar que no existan duplicados.

        MotivoFalloPregunta motivo =
                validarDuplicadosModificacion(
                        pregunta,
                        datos,
                        preguntasExistentes
                );

        if (motivo != null) {

            String mensaje = switch (motivo) {
                case NOMBRE_DUPLICADO ->
                        "Ya existe otra pregunta con el mismo nombre en el factor.";

                case ENUNCIADO_DUPLICADO ->
                        "Ya existe otra pregunta con el mismo enunciado en el factor.";

                case NOMBRE_Y_ENUNCIADO_DUPLICADOS ->
                        "Ya existe otra pregunta con el mismo nombre y enunciado en el factor.";
            };

            throw new ReglaNegocioException(
                    "PREGUNTA_DUPLICADA",
                    mensaje
            );
        }

        // 8. Actualizar las ponderaciones de las opciones existentes.

        for (OpcionPonderadaDTO opcionDTO : datos.opciones()) {

            boolean encontrada = false;

            for (Opcion opcion : pregunta.getOpciones()) {

                if (Objects.equals(
                        opcion.getOrdenVisualizacion(),
                        opcionDTO.orden())) {

                    opcion.setPonderacion(opcionDTO.ponderacion());
                    encontrada = true;
                    break;
                }
            }

            if (!encontrada) {
                throw new ReglaNegocioException(
                        "OPCION_NO_ENCONTRADA",
                        "No se encontro una de las opciones originales de la pregunta."
                );
            }
        }

        // 9. Actualizar los campos editables de la pregunta.

        pregunta.setNombre(datos.nombre().trim());
        pregunta.setEnunciado(datos.enunciado().trim());

        pregunta.setDescripcion(
                datos.descripcion() == null
                        ? null
                        : datos.descripcion().trim()
        );

        // 10. Guardar los cambios.

        boolean actualizada = preguntaDAO.actualizar(pregunta);

        if (!actualizada) {
            throw new ReglaNegocioException(
                    "ERROR_MODIFICACION_PREGUNTA",
                    "No se pudo modificar la pregunta."
            );
        }

        // 11. Crear el registro de auditoria.

        Auditoria auditoria = Auditoria.builder()
                .fechaHora(LocalDateTime.now())
                .usuarioIdLdap(usuarioIdLdap)
                .operacion(TipoOperacionAuditoria.MODIFICACION)
                .entidadAfectada(EntidadAuditable.PREGUNTA)
                .codigoEntidadAfectada(pregunta.getId())
                .build();
        
        // 12. Guardar la auditoria.
        
        boolean auditoriaInsertada = auditoriaDAO.insertar(auditoria);
        
        if (!auditoriaInsertada) {
            throw new ReglaNegocioException(
                    "ERROR_AUDITORIA",
                    "No se pudo registrar la auditoria de la modificacion de la pregunta."
            );
        }
        
        // 13. Confirmar la operacion.
        
        return true;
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
    
    // Validar datos para la modificacion de una pregunta
    
    private void validarDatosModificacion(
            PreguntaModificacionDTO datos,
            Pregunta pregunta) {
    
        List<String> errores = new ArrayList<>();
    
        if (datos == null) {
            throw new ValidacionNegocioException(
                    "Los datos de la modificacion son obligatorios."
            );
        }
    
        if (pregunta == null) {
            throw new IllegalStateException(
                    "La pregunta a modificar no puede ser nula."
            );
        }
    
        // Validar nombre.
    
        if (datos.nombre() == null || datos.nombre().isBlank()) {
            errores.add("El nombre de la pregunta es obligatorio.");
        } else if (datos.nombre().length() > 150) {
            errores.add("El nombre de la pregunta no puede superar los 150 caracteres.");
        }
    
        // Validar enunciado.
    
        if (datos.enunciado() == null || datos.enunciado().isBlank()) {
            errores.add("El enunciado de la pregunta es obligatorio.");
        } else if (datos.enunciado().length() > 1000) {
            errores.add("El enunciado no puede superar los 1000 caracteres.");
        }
    
        // Validar descripcion.
    
        if (datos.descripcion() != null &&
                datos.descripcion().length() > 1000) {
            errores.add("La descripcion no puede superar los 1000 caracteres.");
        }
    
        // Validar opciones.
    
        List<OpcionPonderadaDTO> opcionesRecibidas = datos.opciones();
        List<Opcion> opcionesActuales = pregunta.getOpciones();
    
        if (opcionesRecibidas == null || opcionesRecibidas.size() < 2) {
    
            errores.add("La pregunta debe tener al menos dos opciones.");
    
        } else {
    
            if (opcionesActuales == null ||
                    opcionesActuales.size() != opcionesRecibidas.size()) {
                errores.add("No se pueden agregar ni eliminar opciones durante la modificacion.");
            }
    
            Set<Integer> ordenes = new HashSet<>();
            int totalPonderaciones = 0;
            boolean ponderacionesValidas = true;
    
            for (OpcionPonderadaDTO opcion : opcionesRecibidas) {
    
                if (opcion == null) {
                    errores.add("Existe una opcion sin datos.");
                    ponderacionesValidas = false;
                    continue;
                }
    
                // Validar orden.
    
                if (opcion.orden() == null || opcion.orden() < 1) {
    
                    errores.add("El orden de las opciones debe ser mayor a cero.");
    
                } else if (!ordenes.add(opcion.orden())) {
    
                    errores.add("No puede haber dos opciones con el mismo orden.");
    
                } else if (opcionesActuales != null) {
    
                    // Comprobar que la opcion corresponda a una existente.
    
                    boolean coincideConOriginal = false;
    
                    for (Opcion existente : opcionesActuales) {
    
                        if (existente != null &&
                                Objects.equals(
                                        existente.getOrdenVisualizacion(),
                                        opcion.orden())) {
    
                            coincideConOriginal = true;
    
                            if (!Objects.equals(
                                    existente.getDescripcion(),
                                    opcion.descripcion())) {
    
                                errores.add(
                                        "No se permite modificar el orden ni la descripcion de las opciones."
                                );
                            }
    
                            break;
                        }
                    }
    
                    if (!coincideConOriginal) {
                        errores.add(
                                "Las opciones recibidas no corresponden con las opciones originales."
                        );
                    }
                }
    
                // Validar descripcion de la opcion.
    
                if (opcion.descripcion() == null ||
                        opcion.descripcion().isBlank()) {
    
                    errores.add("Todas las opciones deben tener una descripcion.");
    
                } else if (opcion.descripcion().length() > 300) {
    
                    errores.add("La descripcion de una opcion no puede superar los 300 caracteres.");
                }
    
                // Validar ponderacion.
    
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
                    "Los datos de la modificacion no son validos.",
                    errores
            );
        }
    }
    
    // Validar duplicados durante la modificacion de una pregunta

    private MotivoFalloPregunta validarDuplicadosModificacion(
            Pregunta preguntaActual,
            PreguntaModificacionDTO datos,
            List<Pregunta> preguntasExistentes) {
    
        if (preguntaActual == null || datos == null) {
            throw new ValidacionNegocioException(
                    "No se pudo validar la pregunta a modificar."
            );
        }
    
        if (preguntasExistentes == null) {
            throw new ReglaNegocioException(
                    "ERROR_BUSQUEDA_PREGUNTAS",
                    "No se pudieron consultar las preguntas existentes."
            );
        }
    
        if (preguntaActual.getFactor() == null) {
            throw new IllegalStateException(
                    "La pregunta no tiene un factor asociado."
            );
        }
    
        boolean nombreDuplicado = false;
        boolean enunciadoDuplicado = false;
    
        for (Pregunta existente : preguntasExistentes) {
    
            if (existente == null || existente.isEliminado()) {
                continue;
            }
    
            // Excluir la propia pregunta.
    
            if (Objects.equals(existente.getId(), preguntaActual.getId())) {
                continue;
            }
    
            // Comparar solamente preguntas del mismo factor.
    
            if (existente.getFactor() == null ||
                    !Objects.equals(
                            existente.getFactor().getId(),
                            preguntaActual.getFactor().getId())) {
                continue;
            }
    
            if (normalizar(existente.getNombre()).equals(
                    normalizar(datos.nombre()))) {
    
                nombreDuplicado = true;
            }
    
            if (normalizar(existente.getEnunciado()).equals(
                    normalizar(datos.enunciado()))) {
    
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


}
