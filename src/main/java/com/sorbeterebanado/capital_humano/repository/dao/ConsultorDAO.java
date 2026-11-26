package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.Consultor;
import com.sorbeterebanado.capital_humano.repository.ConsultorRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link Consultor}.
 */
@Repository
@Transactional(readOnly = true)
public class ConsultorDAO {
    private final ConsultorRepository repository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio Spring Data.
     */
    public ConsultorDAO(ConsultorRepository repository) {
        this.repository = repository;
    }

    /**
     * Inserta un consultor nuevo. La unicidad de {@code usuarioIdLdap} la garantiza la
     * base; una violación se propaga como {@code DataAccessException}.
     *
     * @param consultor consultor nuevo, con {@code id} en {@code null}.
     * @return {@code true} si se insertó; {@code false} si es {@code null} o ya tiene id.
     */
    @Transactional
    public boolean insertar(Consultor consultor) {
        if (consultor == null || consultor.getId() != null) {
            return false;
        }
        repository.save(consultor);
        return true;
    }

    /**
     * Actualiza un consultor existente.
     *
     * @param consultor consultor con {@code id} de un registro existente.
     * @return {@code true} si se actualizó; {@code false} si no tiene id o no existe.
     */
    @Transactional
    public boolean actualizar(Consultor consultor) {
        if (consultor == null || consultor.getId() == null || !repository.existsById(consultor.getId())) {
            return false;
        }
        repository.save(consultor);
        return true;
    }

    /**
     * Borra físicamente un consultor (no tiene borrado lógico). Si ya generó
     * evaluaciones, la base rechaza el borrado y se propaga {@code DataIntegrityViolationException}.
     *
     * @param id id del consultor.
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
     * Borra físicamente un consultor identificado por su usuario LDAP. Ver {@link #borrar(long)}.
     *
     * @param idLdap usuario LDAP del consultor.
     * @return {@code true} si se borró; {@code false} si no existía.
     */
    @Transactional
    public boolean borrar(String idLdap) {
        var consultor = buscarPorIdLdap(idLdap);
        return consultor != null && borrar(consultor.getId());
    }

    /**
     * Busca un consultor por su clave primaria.
     *
     * @param id id del consultor.
     * @return el consultor, o {@code null} si no existe.
     */
    public Consultor buscarPorId(long id) {
        return repository.findById(id).orElse(null);
    }

    /**
     * Busca un consultor por su usuario LDAP (coincidencia exacta).
     *
     * @param idLdap usuario LDAP.
     * @return el consultor, o {@code null} si no existe o el argumento es {@code null}.
     */
    public Consultor buscarPorIdLdap(String idLdap) {
        return idLdap == null ? null : repository.findByUsuarioIdLdap(idLdap).orElse(null);
    }

    /**
     * Login de consultor: busca por usuario y contraseña exactos.
     *
     * @param usuario  usuario LDAP.
     * @param password contraseña.
     * @return el consultor, o {@code null} si las credenciales no coinciden.
     */
    public Consultor buscarPorCredenciales(String usuario, String password) {
        if (usuario == null || password == null) {
            return null;
        }
        return repository.findByUsuarioIdLdapAndPassword(usuario, password).orElse(null);
    }
}
