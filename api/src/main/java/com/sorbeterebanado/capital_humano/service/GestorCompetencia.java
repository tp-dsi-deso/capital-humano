
package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.Auditoria;
import com.sorbeterebanado.capital_humano.domain.Competencia;
import com.sorbeterebanado.capital_humano.domain.Consultor;
import com.sorbeterebanado.capital_humano.domain.EntidadAuditable;
import com.sorbeterebanado.capital_humano.domain.TipoOperacionAuditoria;
import com.sorbeterebanado.capital_humano.dto.CompetenciaAltaRequestDTO;
import com.sorbeterebanado.capital_humano.dto.CompetenciaAltaResponseDTO;
import com.sorbeterebanado.capital_humano.exception.RecursoNoEncontradoException;
import com.sorbeterebanado.capital_humano.exception.ReglaNegocioException;
import com.sorbeterebanado.capital_humano.exception.ValidacionNegocioException;
import com.sorbeterebanado.capital_humano.repository.dao.AuditoriaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.CompetenciaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.ConsultorDAO;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Servicio encargado de gestionar las competencias del sistema,
 * incluyendo su alta y el correspondiente registro de auditoría.
 */
@Service
public class GestorCompetencia {

    private final CompetenciaDAO competenciaDAO;
    private final ConsultorDAO consultorDAO;
    private final AuditoriaDAO auditoriaDAO;

    /**
     * Crea el gestor con sus dependencias de acceso a datos.
     *
     * @param competenciaDAO DAO encargado de la persistencia de competencias.
     * @param consultorDAO DAO encargado de recuperar los consultores.
     * @param auditoriaDAO DAO encargado de registrar las operaciones auditadas.
     */
    public GestorCompetencia(
            CompetenciaDAO competenciaDAO,
            ConsultorDAO consultorDAO,
            AuditoriaDAO auditoriaDAO) {

        this.competenciaDAO = competenciaDAO;
        this.consultorDAO = consultorDAO;
        this.auditoriaDAO = auditoriaDAO;
    }

    /**
     * Registra una nueva competencia activa y genera el correspondiente
     * registro de auditoría de alta.
     *
     * @param datos datos validados de la nueva competencia.
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @return datos de la competencia recién registrada, incluyendo su
     *         identificador generado.
     * @throws ValidacionNegocioException si no se informó el consultor.
     * @throws RecursoNoEncontradoException si el consultor no existe.
     * @throws ReglaNegocioException si ya existe una competencia activa
     *         con el mismo nombre.
     * @throws IllegalStateException si no se pudo registrar la competencia
     *         o su auditoría.
     */
    @Transactional
    public CompetenciaAltaResponseDTO registrar(
            CompetenciaAltaRequestDTO datos,
            String usuarioIdLdap) {

        String ldapConsultor = validarConsultor(usuarioIdLdap);

        String nombre = datos.nombre().trim().replaceAll("\\s+", " ");
        String descripcion = datos.descripcion().trim();

        if (competenciaDAO.existeCompetenciaActivaPorNombre(nombre)) {
            throw new ReglaNegocioException(
                    "COMPETENCIA_NOMBRE_DUPLICADO",
                    "Ya existe una competencia con ese nombre.");
        }

        Competencia nuevaCompetencia = Competencia.builder()
                .nombre(nombre)
                .descripcion(descripcion)
                .build();

        if (!competenciaDAO.insertar(nuevaCompetencia)
                || nuevaCompetencia.getId() == null) {

            throw new IllegalStateException(
                    "No se pudo registrar la competencia.");
        }

        registrarAuditoria(
                ldapConsultor,
                TipoOperacionAuditoria.ALTA,
                nuevaCompetencia.getId());

        return new CompetenciaAltaResponseDTO(
                nuevaCompetencia.getId(),
                nuevaCompetencia.getNombre(),
                nuevaCompetencia.getDescripcion());
    }

    /**
     * Verifica que el consultor informado exista en el sistema.
     *
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @return identificador LDAP del consultor recuperado.
     * @throws ValidacionNegocioException si el identificador no fue informado.
     * @throws RecursoNoEncontradoException si el consultor no existe.
     */
    private String validarConsultor(String usuarioIdLdap) {

        if (usuarioIdLdap == null || usuarioIdLdap.isBlank()) {
            throw new ValidacionNegocioException(
                    "No se pudo identificar al consultor autenticado.");
        }

        String ldapNormalizado = usuarioIdLdap.trim()
                .toUpperCase(Locale.ROOT);

        Consultor consultor = consultorDAO.buscarPorIdLdap(ldapNormalizado);

        if (consultor == null) {
            throw new RecursoNoEncontradoException(
                    "No se encontró el consultor autenticado.");
        }

        return consultor.getUsuarioIdLdap();
    }

    /**
     * Registra una operación realizada sobre una competencia.
     *
     * @param usuarioIdLdap identificador LDAP del consultor responsable.
     * @param operacion tipo de operación realizada.
     * @param competenciaId identificador de la competencia afectada.
     * @throws IllegalStateException si no se pudo registrar la auditoría.
     */
    private void registrarAuditoria(
            String usuarioIdLdap,
            TipoOperacionAuditoria operacion,
            Long competenciaId) {

        Auditoria auditoria = Auditoria.builder()
                .fechaHora(LocalDateTime.now())
                .usuarioIdLdap(usuarioIdLdap)
                .operacion(operacion)
                .entidadAfectada(EntidadAuditable.COMPETENCIA)
                .codigoEntidadAfectada(competenciaId)
                .build();

        if (!auditoriaDAO.insertar(auditoria)) {
            throw new IllegalStateException(
                    "No se pudo registrar la auditoría de la operación.");
        }
    }
}
