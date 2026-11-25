import com.sorbeterebanado.capital_humano.domain.Opcion;

import com.sorbeterebanado.capital_humano.dto.PreguntaDetalleDTO;
import com.sorbeterebanado.capital_humano.dto.OpcionPonderadaDTO;

import com.sorbeterebanado.capital_humano.exception.RecursoNoEncontradoException;
import com.sorbeterebanado.capital_humano.exception.ValidacionNegocioException;

import java.util.Comparator;

package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.dao.PreguntaDAO;
import com.sorbeterebanado.capital_humano.dao.FactorDAO;
import com.sorbeterebanado.capital_humano.dao.AuditoriaDAO;

import com.sorbeterebanado.capital_humano.domain.Pregunta;
import com.sorbeterebanado.capital_humano.domain.Factor;
import com.sorbeterebanado.capital_humano.domain.BloquePreguntas;
import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.domain.EstadoUsoPregunta;

import com.sorbeterebanado.capital_humano.dto.PreguntaBusquedaDTO;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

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

}
