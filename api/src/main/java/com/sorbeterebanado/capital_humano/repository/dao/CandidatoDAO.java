package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.Candidato;
import com.sorbeterebanado.capital_humano.repository.CandidatoRepository;
import com.sorbeterebanado.capital_humano.repository.spec.CandidatoSpecs;
import com.sorbeterebanado.capital_humano.repository.util.EstadosCuestionario;
import com.sorbeterebanado.capital_humano.repository.util.Texto;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link Candidato}. Las consultas ignoran los candidatos con borrado
 * lógico, salvo {@link #buscarPorDocumento(String, String)}.
 */
@Repository
@Transactional(readOnly = true)
public class CandidatoDAO {
    private final CandidatoRepository repository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio Spring Data.
     */
    public CandidatoDAO(CandidatoRepository repository) {
        this.repository = repository;
    }

    /**
     * Inserta un candidato nuevo.
     * <p>
     * Solo inserta registros nuevos: si el {@code nro} es {@code null} o ya existe
     * un candidato con ese {@code nro} (activo o dado de baja) devuelve
     * {@code false} sin tocar la base (para modificar usar {@link #actualizar}).
     * Las violaciones de integridad (por ejemplo un índice único parcial) se
     * propagan como {@code DataAccessException}.
     *
     * @param candidato entidad nueva, con {@code nro} asignado; se persiste
     *                  junto con lo que la entidad mapee en cascada.
     * @return {@code true} si se insertó; {@code false} si el argumento es
     *         {@code null}, no tiene nro o el nro ya existe.
     */
    @Transactional
    public boolean insertar(Candidato candidato) {
        if (candidato == null || candidato.getNro() == null || repository.existsById(candidato.getNro())) {
            return false;
        }
        repository.save(candidato);
        return true;
    }

    /**
     * Actualiza un candidato existente (merge de la entidad recibida).
     * <p>
     * Devuelve {@code false} si no tiene {@code nro} o si el registro no existe o
     * está dado de baja, para no modificar ni revivir registros eliminados.
     *
     * @param candidato entidad con {@code nro} de un registro activo.
     * @return {@code true} si se actualizó; {@code false} en caso contrario.
     */
    @Transactional
    public boolean actualizar(Candidato candidato) {
        if (candidato == null || candidato.getNro() == null
                || !repository.existsByNroAndEliminadoFalse(candidato.getNro())) {
            return false;
        }
        repository.save(candidato);
        return true;
    }

    /**
     * Realiza el borrado lógico.
     *
     * @param nro nro del registro.
     * @return {@code true} si se dio de baja; {@code false} si no existía o ya
     *         estaba eliminado.
     */
    @Transactional
    public boolean borrar(long nro) {
        return repository.marcarEliminado(nro) > 0;
    }

    /**
     * Busca un registro activo por nro.
     *
     * @param nro nro del registro.
     * @return la entidad, o {@code null} si no existe o está eliminada.
     */
    public Candidato buscarPorNro(long nro) {
        return repository.findByNroAndEliminadoFalse(nro).orElse(null);
    }

    /**
     * Lista los candidatos activos ordenados por apellido y nombre.
     *
     * @return candidatos activos, en orden.
     */
    public Set<Candidato> buscarTodos() {
        return new LinkedHashSet<>(repository.buscarActivosOrdenados());
    }

    /**
     * Búsqueda con filtros opcionales. Un filtro {@code null} o vacío no restringe.
     * Apellido y nombre buscan "contiene" sin distinguir mayúsculas. Solo
     * candidatos activos se buscan.
     *
     * @param nroCandidato nro del candidato.
     * @param apellido     texto contenido en el apellido.
     * @param nombre       texto contenido en el nombre.
     * @return candidatos que cumplen todos los filtros, ordenados por apellido y nombre.
     */
    public Set<Candidato> buscarCandidatos(Long nroCandidato, String apellido, String nombre) {
        return new LinkedHashSet<>(repository.findAll(CandidatoSpecs.filtros(nroCandidato, apellido, nombre, false)));
    }

    /**
     * Igual que {@link #buscarCandidatos(Long, String, String)} pero solo devuelve
     * los candidatos evaluables: los que no tienen ningún cuestionario ACTIVO ni
     * EN_PROCESO.
     *
     * @param nroCandidato nro del candidato.
     * @param apellido     texto contenido en el apellido.
     * @param nombre       texto contenido en el nombre.
     * @return candidatos evaluables que cumplen los filtros.
     */
    public Set<Candidato> buscarCandidatosEvaluables(Long nroCandidato, String apellido, String nombre) {
        return new LinkedHashSet<>(repository.findAll(CandidatoSpecs.filtros(nroCandidato, apellido, nombre, true)));
    }

    /**
     * Login del candidato: candidato activo con ese documento
     * que tenga un cuestionario con esa clave de ingreso en
     * estado ACTIVO o EN_PROCESO.
     *
     * @param tipoDocumento tipo de documento.
     * @param nroDocumento  número de documento.
     * @param clave         clave de ingreso del cuestionario.
     * @return el candidato, o {@code null} si las credenciales no coinciden.
     */
    public Candidato buscarPorCredenciales(String tipoDocumento, String nroDocumento, String clave) {
        if (Texto.esVacio(tipoDocumento) || Texto.esVacio(nroDocumento) || Texto.esVacio(clave)) {
            return null;
        }
        return repository.buscarPorCredenciales(Texto.normalizar(tipoDocumento), Texto.normalizar(nroDocumento),
                Texto.normalizar(clave), EstadosCuestionario.ABIERTOS).orElse(null);
    }

    /**
     * Inserta muchos candidatos de una vez (importación). Los nros vienen
     * asignados en cada candidato; se omiten los que no tienen nro, los que ya
     * existen en la base (activos o dados de baja) y los nros repetidos dentro del
     * lote. Hibernate agrupa los {@code INSERT} según {@code hibernate.jdbc.batch_size}.
     * Un archivo muy grande conviene partirlo en lotes de unos cientos de filas, cada uno
     * en su propia transacción, para no acumular todo en memoria.
     *
     * @param candidatos candidatos nuevos.
     * @return cantidad de candidatos insertados.
     */
    @Transactional
    public int insertarLote(Collection<Candidato> candidatos) {
        if (candidatos == null || candidatos.isEmpty()) {
            return 0;
        }
        var nros = candidatos.stream()
                .filter(c -> c != null && c.getNro() != null)
                .map(Candidato::getNro)
                .toList();
        var existentes = repository.findAllById(nros).stream()
                .map(Candidato::getNro)
                .collect(Collectors.toSet());
        var vistos = new HashSet<Long>();
        var nuevos = candidatos.stream()
                .filter(c -> c != null && c.getNro() != null
                        && !existentes.contains(c.getNro())
                        && vistos.add(c.getNro()))
                .toList();
        repository.saveAll(nuevos);
        repository.flush();
        return nuevos.size();
    }

    /**
     * Busca por tipo y número de documento incluyendo candidatos eliminados.
     * La restricción única del documento también alcanza a los dados de baja.
     *
     * @param tipoDocumento tipo de documento.
     * @param nroDocumento  número de documento.
     * @return el candidato (revisar {@code isEliminado()}), o {@code null} si no
     *         existe.
     */
    public Candidato buscarPorDocumento(String tipoDocumento, String nroDocumento) {
        if (Texto.esVacio(tipoDocumento) || Texto.esVacio(nroDocumento)) {
            return null;
        }
        return repository.buscarPorDocumento(Texto.normalizar(tipoDocumento), Texto.normalizar(nroDocumento))
                .orElse(null);
    }

    /**
     * Reactiva un candidato dado de baja. Después de reactivarlo se puede modificar
     * con {@link #actualizar(Candidato)}.
     *
     * @param nro nro del candidato.
     * @return {@code true} si se reactivó; {@code false} si no existía o ya estaba activo.
     */
    @Transactional
    public boolean reactivar(long nro) {
        return repository.reactivar(nro) > 0;
    }

    /**
     * Indica si el candidato tiene un cuestionario ACTIVO o EN_PROCESO. Un
     * candidato puede ser evaluado solo si no lo tiene.
     *
     * @param candidatoNro nro del candidato.
     * @return {@code true} si tiene al menos un cuestionario abierto.
     */
    public boolean tieneCuestionarioActivoOEnProceso(long candidatoNro) {
        return repository.tieneCuestionarioEnEstados(candidatoNro, EstadosCuestionario.ABIERTOS);
    }

    /**
     * De los candidatos indicados, devuelve los nros de los que tienen algún
     * cuestionario ACTIVO o EN_PROCESO (no evaluables).
     *
     * @param candidatoNros nros de candidatos a verificar.
     * @return nros de candidatos bloqueados; vacío si {@code candidatoNros} es
     *         {@code null} o vacío.
     */
    public Set<Long> buscarNrosConCuestionarioActivoOEnProceso(Collection<Long> candidatoNros) {
        if (candidatoNros == null || candidatoNros.isEmpty()) {
            return Set.of();
        }
        return new LinkedHashSet<>(
                repository.buscarNrosConCuestionarioEnEstados(candidatoNros, EstadosCuestionario.ABIERTOS));
    }

    /**
     * Busca candidatos por id incluyendo los dados de baja lógica.
     *
     * @param nros nros de candidatos a buscar.
     * @return candidatos encontrados, activos o eliminados; vacío si {@code nros} es {@code null} o vacío.
     */
    public List<Candidato> buscarPorNrosIncluyendoEliminados(Collection<Long> nros) {
        if (nros == null || nros.isEmpty()) {
            return List.of();
        }
        return repository.findAllById(nros);
    }

    /**
     * Guarda los candidatos de una importación y fuerza el volcado a la base.
     *
     * @param candidatos candidatos nuevos o modificados por la importación.
     */
    @Transactional
    public void guardarImportacion(Collection<Candidato> candidatos) {
        if (candidatos == null || candidatos.isEmpty()) {
            return;
        }
        repository.saveAll(candidatos);
        repository.flush();
    }
}
