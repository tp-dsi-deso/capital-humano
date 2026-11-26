package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.Auditoria;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio Spring Data de {@link Auditoria}. La auditoría es de solo alta, por
 * eso no se agregan consultas propias.
 */
public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {
}
