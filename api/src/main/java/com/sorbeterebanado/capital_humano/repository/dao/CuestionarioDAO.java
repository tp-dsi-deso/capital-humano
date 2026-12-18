package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.domain.BloquePreguntas;
import com.sorbeterebanado.capital_humano.domain.ConfiguracionGeneral;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.domain.Evaluacion;
import com.sorbeterebanado.capital_humano.domain.Pregunta;
import com.sorbeterebanado.capital_humano.repository.CuestionarioRepository;
import com.sorbeterebanado.capital_humano.repository.ResultadoCompetenciaRepository;
import com.sorbeterebanado.capital_humano.repository.util.EstadosCuestionario;
import com.sorbeterebanado.capital_humano.repository.util.Texto;
import org.springframework.data.domain.Limit;
import org.springframework.transaction.annotation.Propagation;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link Cuestionario}. El cuestionario no tiene borrado lógico.
 */
@Repository
@Transactional(readOnly = true)
public class CuestionarioDAO {
    private final CuestionarioRepository repository;
    private final ResultadoCompetenciaRepository resultadoCompetenciaRepository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio de cuestionarios.
     * @param resultadoCompetenciaRepository repositorio de resultados (carga de detalle).
     */
    public CuestionarioDAO(CuestionarioRepository repository, ResultadoCompetenciaRepository resultadoCompetenciaRepository) {
        this.repository = repository;
        this.resultadoCompetenciaRepository = resultadoCompetenciaRepository;
    }

    /**
     * Inserta un cuestionario nuevo con sus bloques en cascada.
     *
     * @param cuestionario cuestionario nuevo, con {@code id} en {@code null} y su evaluación asignada.
     * @return {@code true} si se insertó; {@code false} si es {@code null} o ya tiene id.
     */
    @Transactional
    public boolean insertar(Cuestionario cuestionario) {
        if (cuestionario == null || cuestionario.getId() != null) {
            return false;
        }
        repository.save(cuestionario);
        return true;
    }

    /**
     * Actualiza un cuestionario existente.
     *
     * @param cuestionario cuestionario con {@code id} de un registro existente.
     * @return {@code true} si se actualizó; {@code false} si no tiene id o no existe.
     */
    @Transactional
    public boolean actualizar(Cuestionario cuestionario) {
        if (cuestionario == null || cuestionario.getId() == null || !repository.existsById(cuestionario.getId())) {
            return false;
        }
        repository.save(cuestionario);
        return true;
    }

    /**
     * Borra físicamente un cuestionario y, en cascada, sus bloques, respuestas y resultados.
     *
     * @param id id del cuestionario.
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
     * Busca un cuestionario con candidato, puesto, bloques ordenados y las preguntas de
     * cada bloque con sus opciones.
     *
     * @param id id del cuestionario.
     * @return el cuestionario con ese detalle, o {@code null} si no existe.
     */
    public Cuestionario buscarPorId(long id) {
        Cuestionario cuestionario = repository.buscarConBloques(id).orElse(null);
        if (cuestionario != null) {
            repository.cargarBloquesConPreguntas(id);
            Set<Long> preguntaIds = cuestionario.getBloques().stream()
                    .flatMap(b -> b.getPreguntas().stream())
                    .map(Pregunta::getId)
                    .collect(Collectors.toSet());
            if (!preguntaIds.isEmpty()) {
                repository.cargarPreguntasConOpciones(preguntaIds);
            }
        }
        return cuestionario;
    }

    /**
     * Lista todos los cuestionarios con candidato y puesto, del más reciente al más antiguo.
     *
     * @return cuestionarios, en orden.
     */
    public Set<Cuestionario> buscarTodos() {
        return new LinkedHashSet<>(repository.buscarTodosOrdenados());
    }

    /**
     * Busca cuestionarios de las evaluaciones indicadas, con candidato, evaluación y resultados
     * por competencia y por factor ya cargados.
     *
     * @param evaluacionIds ids de evaluaciones.
     * @return cuestionarios ordenados por id; vacío si {@code evaluacionIds} es {@code null} o vacío.
     */
    public Set<Cuestionario> buscarPorEvaluaciones(Set<Long> evaluacionIds) {
        if (evaluacionIds == null || evaluacionIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        List<Cuestionario> cuestionarios = repository.buscarConResultadosPorEvaluaciones(evaluacionIds);
        resultadoCompetenciaRepository.cargarFactoresPorEvaluaciones(evaluacionIds);
        return new LinkedHashSet<>(cuestionarios);
    }

    /**
     * Busca cuestionarios de las evaluaciones y candidatos indicados.
     *
     * @param candidatoNro nro de candidato.
     * @param evaluacionIds ids de evaluaciones.
     * @return cuestionarios de las evaluaciones y candidatos.
     */
    public Set<Cuestionario> buscarPorCandidatoYEvaluaciones(long candidatoNro, Set<Long> evaluacionIds) {
        if (evaluacionIds == null || evaluacionIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        return new LinkedHashSet<>(repository.buscarPorCandidatoYEvaluaciones(candidatoNro, evaluacionIds));
    }

    /**
     * Login del candidato: cuestionario con esa clave de ingreso, en
     * estado ACTIVO o EN_PROCESO, de un candidato activo con ese documento.
     *
     * @param tipoDocumento tipo de documento.
     * @param nroDocumento  número de documento.
     * @param clave         clave de ingreso.
     * @return el cuestionario con candidato y puesto, o {@code null} si las credenciales no coinciden.
     */
    public Cuestionario buscarActivoOEnProcesoPorCredenciales(String tipoDocumento, String nroDocumento, String clave) {
        if (Texto.esVacio(tipoDocumento) || Texto.esVacio(nroDocumento) || Texto.esVacio(clave)) {
            return null;
        }
        return repository.buscarPorCredenciales(Texto.normalizar(tipoDocumento), Texto.normalizar(nroDocumento),
                Texto.normalizar(clave), EstadosCuestionario.ABIERTOS).orElse(null);
    }

    /**
     * Login del candidato en cualquier estado del cuestionario: busca un cuestionario
     * asociado a esa clave de ingreso y a un candidato activo con ese documento, sin
     * filtrar por estado. 
     *
     * @param tipoDocumento tipo de documento.
     * @param nroDocumento  número de documento.
     * @param clave         clave de ingreso.
     * @return el cuestionario con candidato y puesto, o {@code null} si las credenciales no coinciden.
     */
    public Cuestionario buscarPorCredenciales(String tipoDocumento, String nroDocumento, String clave) {
        if (Texto.esVacio(tipoDocumento) || Texto.esVacio(nroDocumento) || Texto.esVacio(clave)) {
            return null;
        }
        return repository.buscarPorCredencialesEnCualquierEstado(
                Texto.normalizar(tipoDocumento),
                Texto.normalizar(nroDocumento),
                Texto.normalizar(clave)).orElse(null);
    }

    /**
     * Indica si ya existe un cuestionario con esa clave de ingreso.
     *
     * @param claveIngreso clave a verificar.
     * @return {@code true} si ya existe.
     */
    public boolean existeClaveIngreso(String claveIngreso) {
        return claveIngreso != null && repository.existsByClaveIngreso(claveIngreso);
    }

    /**
     * Bloque que el candidato debe responder ahora: el de menor {@code numeroBloque} sin
     * completar, con sus preguntas y las opciones de cada una.
     *
     * @param cuestionarioId id del cuestionario.
     * @return el bloque actual, o {@code null} si todos están completos o el cuestionario no existe.
     */
    public BloquePreguntas obtenerBloqueActual(long cuestionarioId) {
        List<Long> pendientes = repository.buscarIdsBloquesPendientes(cuestionarioId, Limit.of(1));
        if (pendientes.isEmpty()) {
            return null;
        }
        BloquePreguntas bloque = repository.cargarBloqueConPreguntas(pendientes.get(0)).orElse(null);
        if (bloque != null && !bloque.getPreguntas().isEmpty()) {
            repository.cargarPreguntasConOpciones(
                    bloque.getPreguntas().stream().map(Pregunta::getId).collect(Collectors.toSet()));
        }
        return bloque;
    }

    /**
     * Busca cuestionarios abiertos que superaron el tiempo máximo (para caducarlos): los ACTIVO
     * creados hace más de {@code tiempoMaxActivoMinutos} y los EN_PROCESO con primer ingreso
     * hace más de {@code tiempoMaxEnProcesoMinutos}. Antes de cambiar el estado de cada uno,
     * se debe tomar {@link #bloquearPorId(long)} y volver a verificar, porque el
     * candidato podría estar entregando justo en ese momento.
     *
     * @param tiempoMaxActivoMinutos    minutos máximos en estado ACTIVO.
     * @param tiempoMaxEnProcesoMinutos minutos máximos en estado EN_PROCESO.
     * @param ahora                     instante de evaluación.
     * @return cuestionarios vencidos, ordenados por id.
     */
    public Set<Cuestionario> buscarVencidos(int tiempoMaxActivoMinutos, int tiempoMaxEnProcesoMinutos,
            LocalDateTime ahora) {
        return new LinkedHashSet<>(repository.buscarVencidos(EstadoCuestionario.ACTIVO, EstadoCuestionario.EN_PROCESO,
                ahora.minusMinutes(tiempoMaxActivoMinutos), ahora.minusMinutes(tiempoMaxEnProcesoMinutos)));
    }

    /**
     * Igual que {@link #buscarVencidos(int, int, LocalDateTime)} con los tiempos de una
     * configuración y el instante actual.
     *
     * @param configuracion configuración con los tiempos máximos.
     * @return cuestionarios vencidos.
     */
    public Set<Cuestionario> buscarVencidos(ConfiguracionGeneral configuracion) {
        return buscarVencidos(configuracion.getTiempoMaxActivoMinutos(), configuracion.getTiempoMaxEnProcesoMinutos(),
                LocalDateTime.now());
    }

    /**
     * Toma un bloqueo de escritura ({@code SELECT ... FOR UPDATE}) sobre el cuestionario y lo
     * devuelve. Se usa al inicio de cada operación del candidato (CU 26: ingresar, guardar un
     * bloque, finalizar) y al caducar cuestionarios.
     *
     * @param id id del cuestionario.
     * @return el cuestionario bloqueado (administrado por la sesión actual), o {@code null} si no existe.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Cuestionario bloquearPorId(long id) {
        return repository.bloquearPorId(id).orElse(null);
    }
}
