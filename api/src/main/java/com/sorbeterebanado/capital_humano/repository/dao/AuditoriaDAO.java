package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.Auditoria;
import com.sorbeterebanado.capital_humano.repository.AuditoriaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link Auditoria}: registra las altas, modificaciones y bajas de PUESTO,
 * COMPETENCIA, FACTOR y PREGUNTA hechas por consultores.
 */
@Repository
@Transactional(readOnly = true)
public class AuditoriaDAO {
    private final AuditoriaRepository repository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio Spring Data.
     */
    public AuditoriaDAO(AuditoriaRepository repository) {
        this.repository = repository;
    }

    /**
     * Inserta un registro de auditoría. Se une a la transacción del gestor que
     * realizó la operación auditada. Los registros no se modifican ni se borran.
     *
     * @param registro registro nuevo, con {@code id} en {@code null}.
     * @return {@code true} si se insertó; {@code false} si es {@code null} o ya tiene id.
     */
    @Transactional
    public boolean insertar(Auditoria registro) {
        if (registro == null || registro.getId() != null) {
            return false;
        }
        repository.save(registro);
        return true;
    }
}
