package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.Consultor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repositorio Spring Data de {@link Consultor}.
 */
public interface ConsultorRepository extends JpaRepository<Consultor, Long> {
    /**
     * Busca un consultor por su usuario LDAP (único).
     *
     * @param usuarioIdLdap usuario LDAP exacto.
     * @return el consultor, o vacío si no existe.
     */
    Optional<Consultor> findByUsuarioIdLdap(String usuarioIdLdap);
}
