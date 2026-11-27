package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.Puesto;
import com.sorbeterebanado.capital_humano.repository.PuestoRepository;
import com.sorbeterebanado.capital_humano.repository.projection.DisponibilidadFactor;
import com.sorbeterebanado.capital_humano.repository.spec.PuestoSpecs;
import com.sorbeterebanado.capital_humano.repository.util.Texto;
import com.sorbeterebanado.capital_humano.domain.Factor;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link Puesto}.
 */
@Repository
@Transactional(readOnly = true)
public class PuestoDAO {
    /** Mínimo de preguntas activas que exige un factor para ser evaluable. */
    public static final int MIN_PREGUNTAS_ACTIVAS_POR_FACTOR = Factor.MINIMO_PREGUNTAS_EVALUACION;;

    private final PuestoRepository repository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio Spring Data.
     */
    public PuestoDAO(PuestoRepository repository) {
        this.repository = repository;
    }

    /**
     * Inserta un puesto nuevo.
     *
     * @param puesto entidad nueva, con {@code id} en {@code null}; se persiste
     *               junto con lo que la entidad mapee en cascada.
     * @return {@code true} si se insertó; {@code false} si el argumento es
     *         {@code null} o ya tiene id.
     */
    @Transactional
    public boolean insertar(Puesto puesto) {
        if (puesto == null || puesto.getId() != null) {
            return false;
        }
        repository.save(puesto);
        return true;
    }

    /**
     * Actualiza un puesto existente.
     *
     * @param puesto entidad con {@code id} de un registro activo.
     * @return {@code true} si se actualizó; {@code false} en caso contrario.
     */
    @Transactional
    public boolean actualizar(Puesto puesto) {
        if (puesto == null || puesto.getId() == null || !repository.existsByIdAndEliminadoFalse(puesto.getId())) {
            return false;
        }
        repository.save(puesto);
        return true;
    }

    /**
     * Realiza borrado lógico.
     *
     * @param id id del registro.
     * @return {@code true} si se dio de baja; {@code false} si no existía o ya
     *         estaba eliminado.
     */
    @Transactional
    public boolean borrar(long id) {
        return repository.marcarEliminado(id) > 0;
    }

    /**
     * Busca un registro activo por id.
     *
     * @param id id del registro.
     * @return la entidad con su empresa y sus requisitos (competencia y puntaje
     *         mínimo) ya cargados, para usarla fuera de la transacción, o
     *         {@code null} si no existe o está eliminada.
     */
    public Puesto buscarPorId(long id) {
        return repository.buscarActivoConRequisitos(id).orElse(null);
    }

    /**
     * Busca todos los puestos activos, listándolos con su empresa cargada,
     * ordenados por nombre.
     *
     * @return puestos activos, en orden.
     */
    public Set<Puesto> buscarTodos() {
        return new LinkedHashSet<>(repository.buscarActivosOrdenados());
    }

    /**
     * Busca puestos activos cuyo nombre contiene el texto, sin distinguir
     * mayúsculas.
     *
     * @param nombre texto a buscar; {@code null} o vacío devuelve todos los
     *               activos.
     * @return puestos que coinciden, con empresa cargada, ordenados por nombre.
     */
    public Set<Puesto> buscarPorNombre(String nombre) {
        return new LinkedHashSet<>(repository.buscarActivosPorNombre(Texto.patronContiene(nombre)));
    }

    /**
     * Búsqueda con filtros opcionales. Un filtro {@code null} o vacío no restringe.
     * Los textos buscan "contiene" sin distinguir mayúsculas.
     * Solo se buscan puestos activos; la empresa llega cargada.
     *
     * @param codigo  id del puesto.
     * @param nombre  texto contenido en el nombre del puesto.
     * @param empresa texto contenido en el nombre de la empresa.
     * @return puestos que cumplen todos los filtros informados, ordenados por
     *         nombre de puesto y empresa.
     */
    public Set<Puesto> buscarPuestos(Long codigo, String nombre, String empresa) {
        return new LinkedHashSet<>(repository.findAll(PuestoSpecs.filtros(codigo, nombre, empresa)));
    }

    /**
     * Verifica si ya existe un puesto activo con ese nombre exacto (sin distinguir
     * mayúsculas) en la empresa.
     *
     * @param nombre    nombre del puesto (se ignoran espacios en los extremos).
     * @param empresaId id de la empresa.
     * @return {@code true} si ya existe.
     */
    public boolean existePuestoActivo(String nombre, long empresaId) {
        return nombre != null && repository.existeActivoPorNombreYEmpresa(Texto.normalizar(nombre), empresaId);
    }

    /**
     * Igual que {@link #existePuestoActivo(String, long)} pero ignora el puesto que
     * se está modificando.
     *
     * @param nombre    nombre del puesto.
     * @param empresaId id de la empresa.
     * @param excluirId id del puesto a ignorar.
     * @return {@code true} si existe otro puesto con ese nombre en la empresa.
     */
    public boolean existePuestoActivo(String nombre, long empresaId, long excluirId) {
        return nombre != null
                && repository.existeActivoPorNombreYEmpresaExcluyendo(Texto.normalizar(nombre), empresaId, excluirId);
    }

    /**
     * Detalle del puesto para evaluar: por cada competencia requerida activa,
     * sus factores activos, el puntaje mínimo y la cantidad de preguntas activas de
     * cada
     * factor.
     *
     * @param puestoId id del puesto.
     * @return filas ordenadas por competencia y número de orden del factor; vacío
     *         si el puesto no tiene requisitos.
     */
    public List<DisponibilidadFactor> buscarDisponibilidadPreguntas(long puestoId) {
        return repository.buscarDisponibilidadPreguntas(puestoId);
    }

    /**
     * Busca puestos activos evaluables con el mínimo estándar de
     * {@value #MIN_PREGUNTAS_ACTIVAS_POR_FACTOR}
     * preguntas activas por factor.
     *
     * @return puestos evaluables, con empresa cargada.
     * @see #buscarPuestosEvaluables(int)
     */
    public Set<Puesto> buscarPuestosEvaluables() {
        return buscarPuestosEvaluables(MIN_PREGUNTAS_ACTIVAS_POR_FACTOR);
    }

    /**
     * Busca puestos activos evaluables, cuyas competencias requeridas están activas
     * y tienen
     * al menos un factor activo con {@code minPreguntas} o más preguntas activas.
     *
     * @param minPreguntas mínimo de preguntas activas que debe tener un factor.
     * @return puestos evaluables, con empresa cargada, ordenados por nombre.
     */
    public Set<Puesto> buscarPuestosEvaluables(int minPreguntas) {
        return new LinkedHashSet<>(repository.buscarEvaluables(minPreguntas));
    }
}
