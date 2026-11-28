package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data de {@link Empresa}.
 */
public interface EmpresaRepository extends JpaRepository<Empresa, Long> {
    /**
     * Busca una empresa activa por id.
     *
     * @param id id de la empresa.
     * @return la empresa, o vacío si no existe o está eliminada.
     */
    Optional<Empresa> findByIdAndEliminadoFalse(Long id);

    /**
     * Indica si existe una empresa activa con ese id.
     *
     * @param id id de la empresa.
     * @return {@code true} si existe y no está eliminada.
     */
    boolean existsByIdAndEliminadoFalse(Long id);

    /**
     * Busca las empresas activas, listándolas ordenadas alfabéticamente.
     *
     * @return empresas activas ordenadas por nombre.
     */
    @Query("select e from Empresa e where e.eliminado = false order by lower(e.nombre), e.id")
    List<Empresa> buscarActivasOrdenadas();

    /**
     * Realiza borrado lógico.
     *
     * @param id id de la empresa.
     * @return filas afectadas (1 si se dio de baja, 0 si no existía o ya estaba eliminada).
     */
    @Modifying(flushAutomatically = true)
    @Query("update Empresa e set e.eliminado = true where e.id = :id and e.eliminado = false")
    int marcarEliminada(@Param("id") Long id);
}
