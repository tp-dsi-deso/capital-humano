package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.Evaluacion;
import com.sorbeterebanado.capital_humano.repository.CuestionarioRepository;
import com.sorbeterebanado.capital_humano.repository.EvaluacionRepository;
import com.sorbeterebanado.capital_humano.repository.ResultadoCompetenciaRepository;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.repository.projection.PuestoConEvaluaciones;
import com.sorbeterebanado.capital_humano.repository.util.Texto;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link Evaluacion}.
 */
@Repository
@Transactional(readOnly = true)
public class EvaluacionDAO {
    private final EvaluacionRepository repository;
    private final CuestionarioRepository cuestionarioRepository;
    private final ResultadoCompetenciaRepository resultadoCompetenciaRepository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio de evaluaciones.
     * @param cuestionarioRepository repositorio de cuestionarios (carga de detalle).
     * @param resultadoCompetenciaRepository repositorio de resultados (carga de detalle).
     */
    public EvaluacionDAO(EvaluacionRepository repository, CuestionarioRepository cuestionarioRepository, ResultadoCompetenciaRepository resultadoCompetenciaRepository) {
        this.repository = repository;
        this.cuestionarioRepository = cuestionarioRepository;
        this.resultadoCompetenciaRepository = resultadoCompetenciaRepository;
    }

    /**
     * Inserta una evaluación nueva con todos sus cuestionarios y los bloques de cada
     * uno (o se guarda todo o nada).
     *
     * @param evaluacion evaluación nueva, con {@code id} en {@code null}; sus cuestionarios deben
     *                   estar agregados con {@link Evaluacion#agregarCuestionario}.
     * @return {@code true} si se insertó; {@code false} si es {@code null} o ya tiene id.
     */
    @Transactional
    public boolean insertar(Evaluacion evaluacion) {
        if (evaluacion == null || evaluacion.getId() != null) {
            return false;
        }
        repository.save(evaluacion);
        repository.flush();
        return true;
    }

    /**
     * Actualiza una evaluación existente (se realiza cascada a sus cuestionarios).
     *
     * @param evaluacion evaluación con {@code id} de un registro existente.
     * @return {@code true} si se actualizó; {@code false} si no tiene id o no existe.
     */
    @Transactional
    public boolean actualizar(Evaluacion evaluacion) {
        if (evaluacion == null || evaluacion.getId() == null || !repository.existsById(evaluacion.getId())) {
            return false;
        }
        repository.save(evaluacion);
        return true;
    }

    /**
     * Borra físicamente una evaluación y, en cascada, sus cuestionarios, bloques, respuestas y resultados.
     *
     * @param id id de la evaluación.
     * @return {@code true} si se borró; {@code false} si no existía.
     */
    @Transactional
    public boolean borrar(long id) {
        if (!repository.existsById(id)) {
            return false;
        }
        repository.deleteById(id);
        repository.flush();
        return true;
    }

    /**
     * Busca una evaluación con su puesto (y empresa), su consultor y sus cuestionarios con el candidato de cada uno.
     *
     * @param id id de la evaluación.
     * @return la evaluación con ese detalle, o {@code null} si no existe.
     */
    public Evaluacion buscarPorId(long id) {
        return repository.buscarConCuestionarios(id).orElse(null);
    }

    /**
     * Busca la evaluación más reciente creada por un consultor con su puesto,
     * empresa, cuestionarios, candidatos y configuración asociada.
     *
     * @param usuarioIdLdap usuario LDAP del consultor.
     * @return la última evaluación del consultor, o {@code null} si no posee ninguna.
     */
    public Evaluacion buscarUltimaPorConsultor(String usuarioIdLdap) {
        if (Texto.esVacio(usuarioIdLdap)) {
            return null;
        }
        String ldapNormalizado = usuarioIdLdap.strip().toUpperCase(Locale.ROOT);
        List<Long> ids = repository.buscarUltimoIdPorConsultor(ldapNormalizado, Limit.of(1));
        if (ids.isEmpty()) {
            return null;
        }
        return repository.buscarConCuestionariosYConfiguracion(ids.get(0)).orElse(null);
    }

    /**
     * Busca todas las evaluaciones, listándolas con puesto, empresa y consultor (sin
     * cuestionarios), de la más reciente a la más antigua.
     *
     * @return evaluaciones, en orden.
     */
    public Set<Evaluacion> buscarTodos() {
        return new LinkedHashSet<>(repository.buscarTodasOrdenadas());
    }

    /**
     * Busca evaluaciones de un puesto, con consultor y cuestionarios (con su candidato), de la más reciente a la más antigua.
     *
     * @param puestoId id del puesto.
     * @return evaluaciones del puesto.
     */
    public Set<Evaluacion> buscarPorPuesto(long puestoId) {
        return new LinkedHashSet<>(repository.buscarPorPuestoConCuestionarios(puestoId));
    }

    /**
     * Carga completa de evaluaciones para el orden de mérito.
     *
     * @param ids ids de evaluaciones.
     * @return evaluaciones ordenadas por id, con el grafo inicializado; vacío si {@code ids} es {@code null} o vacío.
     */
    public Set<Evaluacion> buscarPorIds(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new LinkedHashSet<>();
        }
        List<Evaluacion> evaluaciones = repository.buscarPorIdsConCuestionarios(ids);
        if (evaluaciones.isEmpty()) {
            return new LinkedHashSet<>();
        }
        // Las cuatro consultas siguientes inicializan, en la sesión actual, colecciones de
        // entidades que ya están cargadas.
        repository.cargarRequisitosDePuestos(ids);
        cuestionarioRepository.buscarConResultadosPorEvaluaciones(ids);
        resultadoCompetenciaRepository.cargarFactoresPorEvaluaciones(ids);
        cuestionarioRepository.cargarRespuestasPorEvaluaciones(ids);
        return new LinkedHashSet<>(evaluaciones);
    }

    /**
     * Busca puestos activos con al menos una evaluación.
     * Los textos buscan "contiene" sin distinguir mayúsculas.
     *
     * @param codigo  id del puesto.
     * @param nombre  texto contenido en el nombre del puesto.
     * @param empresa texto contenido en el nombre de la empresa.
     * @return un resumen por puesto, ordenado por nombre.
     */
    public List<PuestoConEvaluaciones> buscarPuestosConEvaluaciones(Long codigo, String nombre, String empresa) {
        return repository.resumirPuestosConEvaluaciones(EstadoCuestionario.COMPLETO).stream()
                .filter(p -> codigo == null || codigo.equals(p.puestoId()))
                .filter(p -> contiene(p.puestoNombre(), nombre))
                .filter(p -> contiene(p.empresaNombre(), empresa))
                .toList();
    }

    /**
     * Igual que {@link #buscarPuestosConEvaluaciones(Long, String, String)} sin filtros.
     *
     * @return todos los puestos activos con evaluaciones.
     */
    public List<PuestoConEvaluaciones> buscarPuestosConEvaluaciones() {
        return buscarPuestosConEvaluaciones(null, null, null);
    }

    private static boolean contiene(String campo, String filtro) {
        return Texto.esVacio(filtro)
                || (campo != null && campo.toLowerCase(Locale.ROOT).contains(filtro.strip().toLowerCase(Locale.ROOT)));
    }
}
