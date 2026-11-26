package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.Pregunta;
import com.sorbeterebanado.capital_humano.domain.EstadoUsoPregunta;
import com.sorbeterebanado.capital_humano.repository.PreguntaRepository;
import com.sorbeterebanado.capital_humano.repository.spec.PreguntaSpecs;
import com.sorbeterebanado.capital_humano.repository.util.EstadosCuestionario;
import com.sorbeterebanado.capital_humano.repository.util.Texto;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link Pregunta}.
 * Aquí las opciones ({@code Opcion}) viajan dentro del agregado {@code Pregunta}: se
 * insertan en cascada y las que se quiten de la colección se eliminan (orphanRemoval).
 */
@Repository
@Transactional(readOnly = true)
public class PreguntaDAO {
    private final PreguntaRepository repository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio Spring Data.
     */
    public PreguntaDAO(PreguntaRepository repository) {
        this.repository = repository;
    }

    /**
     * Inserta una pregunta nueva.
     *
     * @param pregunta entidad nueva, con {@code id} en {@code null}; se persiste junto con lo que la entidad mapee en cascada.
     * @return {@code true} si se insertó; {@code false} si el argumento es {@code null} o ya tiene id.
     */
    @Transactional
    public boolean insertar(Pregunta pregunta) {
        if (pregunta == null || pregunta.getId() != null) {
            return false;
        }
        repository.save(pregunta);
        return true;
    }

    /**
     * Actualiza una pregunta existente (merge de la entidad recibida).
     *
     * @param pregunta entidad con {@code id} de un registro activo.
     * @return {@code true} si se actualizó; {@code false} en caso contrario.
     */
    @Transactional
    public boolean actualizar(Pregunta pregunta) {
        if (pregunta == null || pregunta.getId() == null || !repository.existsByIdAndEliminadoFalse(pregunta.getId())) {
            return false;
        }
        repository.save(pregunta);
        return true;
    }

    /**
     * Realiza borrado lógico.
     *
     * @param id id del registro.
     * @return {@code true} si se dio de baja; {@code false} si no existía o ya estaba eliminado.
     */
    @Transactional
    public boolean borrar(long id) {
        return repository.marcarEliminada(id) > 0;
    }

    /**
     * Busca un registro activo por id.
     *
     * @param id id del registro.
     * @return la entidad con factor, competencia y opciones (ordenadas por {@code ordenVisualizacion}) cargados, o {@code null} si no existe o está eliminada.
     */
    public Pregunta buscarPorId(long id) {
        return repository.buscarActivaConDetalle(id).orElse(null);
    }

    /**
     * Lista todas las preguntas activas con factor y competencia cargados, ordenadas
     * por competencia, factor y nombre.
     *
     * @return preguntas activas, en orden.
     */
    public Set<Pregunta> buscarTodos() {
        return new LinkedHashSet<>(repository.buscarActivasOrdenadas());
    }

    /**
     * Lista las preguntas activas de un factor, ordenadas por nombre.
     *
     * @param factorId id del factor.
     * @return preguntas activas del factor.
     */
    public Set<Pregunta> buscarPorFactor(long factorId) {
        return new LinkedHashSet<>(repository.buscarActivasPorFactor(factorId));
    }

    /**
     * Búsqueda multicriterio de preguntas. Un filtro {@code null} o vacío no restringe.
     * Los textos buscan "contiene" sin distinguir mayúsculas.
     * Solo se buscan preguntas activas; factor y competencia llegan cargados.
     *
     * @param nombreCompetencia texto contenido en el nombre de la competencia.
     * @param nombreFactor      texto contenido en el nombre del factor.
     * @param nombrePregunta    texto contenido en el nombre de la pregunta.
     * @param estadosUso        estados a incluir; {@code null}, vacío o los tres no restringe.
     * @return preguntas que cumplen todos los filtros, ordenadas por competencia, factor y nombre.
     */
    public Set<Pregunta> buscarPreguntas(String nombreCompetencia, String nombreFactor, String nombrePregunta,
            Set<EstadoUsoPregunta> estadosUso) {
        return new LinkedHashSet<>(repository.findAll(
                PreguntaSpecs.filtros(nombreCompetencia, nombreFactor, nombrePregunta, estadosUso)));
    }

    /**
     * Estado de uso de una pregunta:
     * <ul>
     * <li>{@code BLOQUEADA}: está en un bloque de algún cuestionario COMPLETO,
     * INCOMPLETO o SIN_CONTESTAR. No se puede modificar ni dar de baja.</li>
     * <li>{@code EN_CURSO}: no está bloqueada pero está en un bloque de un cuestionario
     * ACTIVO o EN_PROCESO. Tampoco se puede modificar ni dar de baja.</li>
     * <li>{@code LIBRE}: no está en ningún bloque de esos cuestionarios.</li>
     * </ul>
     *
     * @param preguntaId id de la pregunta.
     * @return el estado de uso; {@code LIBRE} también para un id inexistente.
     */
    public EstadoUsoPregunta estadoUso(long preguntaId) {
        return calcularEstadosUso(Set.of(preguntaId)).get(preguntaId);
    }

    /**
     * Calcula el estado de uso de varias preguntas.
     *
     * @param preguntaIds ids de las preguntas.
     * @return mapa id a estado de uso, en el orden recibido; vacío si no se recibieron ids.
     */
    public Map<Long, EstadoUsoPregunta> calcularEstadosUso(Collection<Long> preguntaIds) {
        if (preguntaIds == null || preguntaIds.isEmpty()) {
            return Map.of();
        }
        var bloqueadas = new HashSet<>(repository.buscarIdsUsadasEnEstados(preguntaIds, EstadosCuestionario.CERRADOS));
        var enCurso = new HashSet<>(repository.buscarIdsUsadasEnEstados(preguntaIds, EstadosCuestionario.ABIERTOS));
        var estados = new LinkedHashMap<Long, EstadoUsoPregunta>();
        for (Long id : preguntaIds) {
            estados.put(id, bloqueadas.contains(id) ? EstadoUsoPregunta.BLOQUEADA
                    : enCurso.contains(id) ? EstadoUsoPregunta.EN_CURSO : EstadoUsoPregunta.LIBRE);
        }
        return estados;
    }

    /**
     * Verifica si hay una pregunta activa con ese nombre exacto, sin distinguir mayúsculas.
     *
     * @param nombre nombre a verificar (se ignoran espacios en los extremos).
     * @return {@code true} si ya existe.
     */
    public boolean existePreguntaActivaPorNombre(String nombre) {
        return nombre != null && repository.existeActivaPorNombre(Texto.normalizar(nombre));
    }

    /**
     * Igual que {@link #existePreguntaActivaPorNombre(String)} pero ignora la pregunta que se está modificando.
     *
     * @param nombre    nombre a verificar.
     * @param excluirId id de la pregunta a ignorar.
     * @return {@code true} si existe otra pregunta activa con ese nombre.
     */
    public boolean existePreguntaActivaPorNombre(String nombre, long excluirId) {
        return nombre != null && repository.existeActivaPorNombreExcluyendo(Texto.normalizar(nombre), excluirId);
    }

    /**
     * Verifica si hay una pregunta activa con ese enunciado exacto, sin distinguir mayúsculas.
     *
     * @param enunciado enunciado a verificar (se ignoran espacios en los extremos).
     * @return {@code true} si ya existe.
     */
    public boolean existePreguntaActivaPorEnunciado(String enunciado) {
        return enunciado != null && repository.existeActivaPorEnunciado(Texto.normalizar(enunciado));
    }

    /**
     * Igual que {@link #existePreguntaActivaPorEnunciado(String)} pero ignora la pregunta que se está modificando.
     *
     * @param enunciado enunciado a verificar.
     * @param excluirId id de la pregunta a ignorar.
     * @return {@code true} si existe otra pregunta activa con ese enunciado.
     */
    public boolean existePreguntaActivaPorEnunciado(String enunciado, long excluirId) {
        return enunciado != null
                && repository.existeActivaPorEnunciadoExcluyendo(Texto.normalizar(enunciado), excluirId);
    }
}
