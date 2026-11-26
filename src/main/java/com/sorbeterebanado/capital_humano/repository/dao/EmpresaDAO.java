package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.Empresa;
import com.sorbeterebanado.capital_humano.repository.EmpresaRepository;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link Empresa}.
 */
@Repository
@Transactional(readOnly = true)
public class EmpresaDAO {
    private final EmpresaRepository repository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio Spring Data.
     */
    public EmpresaDAO(EmpresaRepository repository) {
        this.repository = repository;
    }

    /**
     * Inserta una empresa nueva.
     * <p>
     * Solo inserta registros nuevos: si el objeto ya tiene {@code id} devuelve
     * {@code false} sin tocar la base (para modificar usar {@link #actualizar}).
     *
     * @param empresa entidad nueva, con {@code id} en {@code null}; se persiste junto con lo que la entidad mapee en cascada.
     * @return {@code true} si se insertó; {@code false} si el argumento es {@code null} o ya tiene id.
     */
    @Transactional
    public boolean insertar(Empresa empresa) {
        if (empresa == null || empresa.getId() != null) {
            return false;
        }
        repository.save(empresa);
        return true;
    }

    /**
     * Actualiza una empresa existente.
     *
     * @param empresa entidad con {@code id} de un registro activo.
     * @return {@code true} si se actualizó; {@code false} en caso contrario.
     */
    @Transactional
    public boolean actualizar(Empresa empresa) {
        if (empresa == null || empresa.getId() == null || !repository.existsByIdAndEliminadoFalse(empresa.getId())) {
            return false;
        }
        repository.save(empresa);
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
     * @return la entidad, o {@code null} si no existe o está eliminada.
     */
    public Empresa buscarPorId(long id) {
        return repository.findByIdAndEliminadoFalse(id).orElse(null);
    }

    /**
     * Lista las empresas activas ordenadas alfabéticamente por nombre.
     *
     * @return empresas activas, en orden; vacío si no hay.
     */
    public Set<Empresa> buscarTodos() {
        return new LinkedHashSet<>(repository.buscarActivasOrdenadas());
    }
}
