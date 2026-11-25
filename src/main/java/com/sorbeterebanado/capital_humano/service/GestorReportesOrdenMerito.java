package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.dao.CuestionarioDAO;
import com.sorbeterebanado.capital_humano.dao.EvaluacionDAO;
import com.sorbeterebanado.capital_humano.dao.PuestoDAO;
import com.sorbeterebanado.capital_humano.dao.ResultadoCompetenciaDAO;
import com.sorbeterebanado.capital_humano.domain.Candidato;
import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.domain.Evaluacion;
import com.sorbeterebanado.capital_humano.domain.Puesto;
import com.sorbeterebanado.capital_humano.domain.PuestoCompetencia;
import com.sorbeterebanado.capital_humano.domain.ResultadoCompetencia;
import com.sorbeterebanado.capital_humano.dto.CandidatoAptoDTO;
import com.sorbeterebanado.capital_humano.dto.CandidatoEvaluacionItemDTO;
import com.sorbeterebanado.capital_humano.dto.CandidatoNoAptoDTO;
import com.sorbeterebanado.capital_humano.dto.DetalleCandidatoEvaluacionesDTO;
import com.sorbeterebanado.capital_humano.dto.EvaluacionResumenDTO;
import com.sorbeterebanado.capital_humano.dto.OrdenMeritoDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoOrdenMeritoDTO;
import com.sorbeterebanado.capital_humano.exception.RecursoNoEncontradoException;
import com.sorbeterebanado.capital_humano.exception.ValidacionNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

//Gestor del Caso de Uso 28: Emitir orden de mérito
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GestorReportesOrdenMerito {

    private static final int ESCALA_PUNTAJE = 2;

    private final PuestoDAO puestoDAO;
    private final EvaluacionDAO evaluacionDAO;
    private final CuestionarioDAO cuestionarioDAO;
    private final ResultadoCompetenciaDAO resultadoCompetenciaDAO;
    //Resultado interno de si el candidato tiene o no cuestionarios completos
    private record Clasificacion(Candidato candidato, boolean apto, BigDecimal puntaje, String motivo,
            boolean tieneCuestionariosCompletos) {
    }

    //@param codigo  código del puesto, o nulo para no filtrar
    //@param nombre  texto contenido en el nombre del puesto, o nulo
    //@param empresa texto contenido en el nombre de la empresa, o nulo
    //@return puestos que cumplen los criterios
    
    public List<PuestoOrdenMeritoDTO> buscarPuestos(Long codigo, String nombre, String empresa) {
        List<Puesto> puestos = puestoDAO.buscarPuestos(codigo, textoONulo(nombre), textoONulo(empresa));
        return puestos.stream().map(this::armarPuestoOrdenMeritoDTO).toList();
    }

    //@param puestoId código del puesto
    //@throws RecursoNoEncontradoException si el puesto no existe o está dado de baja
  
    public List<EvaluacionResumenDTO> obtenerEvaluacionesDisponibles(Long puestoId) {
        obtenerPuestoActivo(puestoId);
        return evaluacionDAO.buscarPorPuesto(puestoId).stream()
                .map(this::armarEvaluacionResumenDTO)
                .toList();
    }
//Genera el orden de mérito de un puesto para las evaluaciones indicadas.
    
     //@param puestoId        código del puesto
     //@param evaluacionesIds evaluaciones a considerar (al menos una, todas del puesto)
     //@param consultorEmisor identificador del consultor que emite el reporte
     //@return aptos por puntaje descendente y no aptos (primero los que no alcanzan el mínimo, luego los incompletos)
     //@throws RecursoNoEncontradoException si el puesto no existe
     //@throws ValidacionNegocioException   si no se seleccionan evaluaciones o
  
    public OrdenMeritoDTO generarOrdenMerito(Long puestoId, Collection<Long> evaluacionesIds,
            String consultorEmisor) {
        Set<Long> seleccionadas = normalizarEvaluaciones(evaluacionesIds);
        Puesto puesto = obtenerPuestoActivo(puestoId);
        validarEvaluacionesDelPuesto(puestoId, seleccionadas);

        List<Cuestionario> cuestionarios = cuestionarioDAO.buscarPorEvaluaciones(seleccionadas);
        Map<Long, List<ResultadoCompetencia>> resultados = cargarResultados(cuestionarios);

        Map<Long, List<Cuestionario>> porCandidato = cuestionarios.stream()
                .collect(Collectors.groupingBy(c -> c.getCandidato().getId(), LinkedHashMap::new,
                        Collectors.toList()));

        List<Clasificacion> clasificados = porCandidato.values().stream()
                .map(lista -> clasificar(lista.get(0).getCandidato(), lista, seleccionadas,
                        puesto.getCompetencias(), resultados))
                .toList();

        List<CandidatoAptoDTO> aptos = clasificados.stream()
                .filter(Clasificacion::apto)
                .sorted(porPuntajeDescYNombre())
                .map(this::armarCandidatoAptoDTO)
                .toList();
        List<CandidatoNoAptoDTO> noAptos = clasificados.stream()
                .filter(c -> !c.apto())
                .sorted(porPuntajeDescYNombre())
                .map(this::armarCandidatoNoAptoDTO)
                .toList();

        return new OrdenMeritoDTO(
                puesto.getNombre(),
                puesto.getEmpresa().getNombre(),
                seleccionadas.stream().map(this::nombreEvaluacion).collect(Collectors.joining(", ")),
                LocalDateTime.now(),
                consultorEmisor,
                aptos.size(),
                noAptos.size(),
                aptos,
                noAptos);
    }


     //@param candidatoId     código del candidato
     //@param evaluacionesIds evaluaciones consideradas
     //@throws ValidacionNegocioException   si no se seleccionan evaluaciones
     //@throws RecursoNoEncontradoException si el candidato no tiene cuestionarios en esas evaluaciones
    
    public DetalleCandidatoEvaluacionesDTO obtenerDetalleCandidato(Long candidatoId,
            Collection<Long> evaluacionesIds) {
        Set<Long> seleccionadas = normalizarEvaluaciones(evaluacionesIds);
        List<Cuestionario> cuestionarios = cuestionarioDAO.buscarPorCandidatoYEvaluaciones(candidatoId,
                seleccionadas);
        if (cuestionarios.isEmpty()) {
            throw new RecursoNoEncontradoException(
                    "El candidato " + candidatoId + " no posee cuestionarios en las evaluaciones seleccionadas");
        }

        Candidato candidato = cuestionarios.get(0).getCandidato();
        Long puestoId = cuestionarios.get(0).getEvaluacion().getPuesto().getId();
        Puesto puesto = obtenerPuestoActivo(puestoId);
        Clasificacion clasificacion = clasificar(candidato, cuestionarios, seleccionadas,
                puesto.getCompetencias(), cargarResultados(cuestionarios));

        List<CandidatoEvaluacionItemDTO> items = cuestionarios.stream()
                .map(this::armarCandidatoEvaluacionItemDTO)
                .toList();

        return new DetalleCandidatoEvaluacionesDTO(
                candidato.getId(),
                candidato.getApellido() + ", " + candidato.getNombre(),
                candidato.getTipoDoc(),
                candidato.getNroDoc(),
                clasificacion.puntaje(),
                items);
    }

   //Clasificacion: determina si el candidato es apto
    private Clasificacion clasificar(Candidato candidato, List<Cuestionario> cuestionarios,
            Set<Long> evaluacionesSeleccionadas, List<PuestoCompetencia> requisitos,
            Map<Long, List<ResultadoCompetencia>> resultados) {

        boolean tieneCompletos = cuestionarios.stream().anyMatch(this::estaCompleto);

        Map<Long, Cuestionario> porEvaluacion = cuestionarios.stream()
                .collect(Collectors.toMap(c -> c.getEvaluacion().getId(), Function.identity(), (a, b) -> a));
        List<String> pendientes = evaluacionesSeleccionadas.stream()
                .filter(id -> !porEvaluacion.containsKey(id) || !estaCompleto(porEvaluacion.get(id)))
                .map(id -> "E" + id)
                .toList();
        if (!pendientes.isEmpty()) {
            return new Clasificacion(candidato, false, null,
                    "No completó las evaluaciones: " + String.join(", ", pendientes), tieneCompletos);
        }

        List<String> insatisfechas = new ArrayList<>();
        List<BigDecimal> puntajes = new ArrayList<>();
        for (PuestoCompetencia requisito : requisitos) {
            Long competenciaId = requisito.getCompetencia().getId();
            BigDecimal puntaje = promedio(cuestionarios.stream()
                    .flatMap(c -> resultados.getOrDefault(c.getId(), List.of()).stream())
                    .filter(rc -> rc.getCompetencia().getId().equals(competenciaId))
                    .map(ResultadoCompetencia::getPuntaje)
                    .toList());
            puntajes.add(puntaje);
            BigDecimal minimo = BigDecimal.valueOf(requisito.getPuntajeMinimo());
            if (puntaje.compareTo(minimo) < 0) {
                insatisfechas.add(requisito.getCompetencia().getNombre() + " (" + puntaje + " de " + minimo + ")");
            }
        }

        BigDecimal total = requisitos.isEmpty()
                ? promedio(cuestionarios.stream().map(Cuestionario::getPuntajeObtenido)
                        .filter(p -> p != null).toList())
                : promedio(puntajes);

        if (insatisfechas.isEmpty()) {
            return new Clasificacion(candidato, true, total, null, true);
        }
        return new Clasificacion(candidato, false, total,
                "No alcanza puntaje mínimo en: " + String.join(", ", insatisfechas), true);
    }

    //Mayor puntaje primero, desempata por orden alfabetico 
    private Comparator<Clasificacion> porPuntajeDescYNombre() {
        return Comparator
                .comparing(Clasificacion::puntaje, Comparator.nullsLast(Comparator.<BigDecimal>reverseOrder()))
                .thenComparing(c -> c.candidato().getApellido(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(c -> c.candidato().getNombre(), String.CASE_INSENSITIVE_ORDER);
    }

    private BigDecimal promedio(List<BigDecimal> valores) {
        if (valores.isEmpty()) {
            return BigDecimal.ZERO.setScale(ESCALA_PUNTAJE, RoundingMode.HALF_UP);
        }
        return valores.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(valores.size()), ESCALA_PUNTAJE, RoundingMode.HALF_UP);
    }

    private boolean estaCompleto(Cuestionario cuestionario) {
        return cuestionario.getEstado() == EstadoCuestionario.COMPLETO;
    }

    //carga y validaciones
    private Puesto obtenerPuestoActivo(Long puestoId) {
        return puestoDAO.buscarPorIdConRequisitos(puestoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el puesto " + puestoId));
    }

    private Set<Long> normalizarEvaluaciones(Collection<Long> evaluacionesIds) {
        if (evaluacionesIds == null || evaluacionesIds.isEmpty()) {
            throw new ValidacionNegocioException("Debe seleccionar al menos una evaluación");
        }
        return new TreeSet<>(evaluacionesIds);
    }

    private void validarEvaluacionesDelPuesto(Long puestoId, Set<Long> seleccionadas) {
        Set<Long> delPuesto = evaluacionDAO.buscarPorPuesto(puestoId).stream()
                .map(Evaluacion::getId)
                .collect(Collectors.toSet());
        List<String> ajenas = seleccionadas.stream()
                .filter(id -> !delPuesto.contains(id))
                .map(this::nombreEvaluacion)
                .toList();
        if (!ajenas.isEmpty()) {
            throw new ValidacionNegocioException(
                    "Hay evaluaciones que no pertenecen al puesto seleccionado", ajenas);
        }
    }

   //carga en una sola consulta los resultados de las competencias
    private Map<Long, List<ResultadoCompetencia>> cargarResultados(List<Cuestionario> cuestionarios) {
        List<Long> completos = cuestionarios.stream()
                .filter(this::estaCompleto)
                .map(Cuestionario::getId)
                .toList();
        if (completos.isEmpty()) {
            return Map.of();
        }
        return resultadoCompetenciaDAO.buscarPorCuestionarios(completos).stream()
                .collect(Collectors.groupingBy(rc -> rc.getCuestionario().getId()));
    }

    private String textoONulo(String texto) {
        return texto == null ? "" : texto.trim();
    }

    private String nombreEvaluacion(Long evaluacionId) {
        return "Evaluación #" + evaluacionId;
    }

        //arma DTOs
    private PuestoOrdenMeritoDTO armarPuestoOrdenMeritoDTO(Puesto puesto) {
        List<Evaluacion> evaluaciones = evaluacionDAO.buscarPorPuesto(puesto.getId());
        int candidatos = (int) evaluaciones.stream()
                .flatMap(e -> e.getCuestionarios().stream())
                .map(c -> c.getCandidato().getId())
                .distinct()
                .count();
        int completas = (int) evaluaciones.stream()
                .filter(e -> !e.getCuestionarios().isEmpty()
                        && e.getCuestionarios().stream().allMatch(this::estaCompleto))
                .count();
        return new PuestoOrdenMeritoDTO(puesto.getId(), puesto.getNombre(), puesto.getEmpresa().getNombre(),
                candidatos, completas);
    }

    private EvaluacionResumenDTO armarEvaluacionResumenDTO(Evaluacion evaluacion) {
        return new EvaluacionResumenDTO(evaluacion.getId(), nombreEvaluacion(evaluacion.getId()),
                evaluacion.getFechaCreacion());
    }

    private CandidatoAptoDTO armarCandidatoAptoDTO(Clasificacion c) {
        Candidato cand = c.candidato();
        return new CandidatoAptoDTO(cand.getId(), cand.getTipoDoc(), cand.getNroDoc(), cand.getApellido(),
                cand.getNombre(), c.puntaje());
    }

    private CandidatoNoAptoDTO armarCandidatoNoAptoDTO(Clasificacion c) {
        Candidato cand = c.candidato();
        return new CandidatoNoAptoDTO(cand.getId(), cand.getTipoDoc(), cand.getNroDoc(), cand.getApellido(),
                cand.getNombre(), c.motivo(), c.puntaje(), c.tieneCuestionariosCompletos());
    }

    private CandidatoEvaluacionItemDTO armarCandidatoEvaluacionItemDTO(Cuestionario c) {
        Long evaluacionId = c.getEvaluacion().getId();
        return new CandidatoEvaluacionItemDTO(evaluacionId, nombreEvaluacion(evaluacionId),
                c.getPuntajeObtenido(), c.getEstado().name(), c.getFechaPrimerIngreso(),
                c.getFechaHoraFinalizacion(), c.getFechaUltimoIngreso(), c.getCantAccesos());
    }
}
