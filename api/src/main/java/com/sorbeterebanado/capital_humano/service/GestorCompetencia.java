
package com.sorbeterebanado.capital_humano.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sorbeterebanado.capital_humano.domain.Auditoria;
import com.sorbeterebanado.capital_humano.domain.Competencia;
import com.sorbeterebanado.capital_humano.domain.Consultor;
import com.sorbeterebanado.capital_humano.domain.EntidadAuditable;
import com.sorbeterebanado.capital_humano.domain.Factor;
import com.sorbeterebanado.capital_humano.domain.TipoOperacionAuditoria;
import com.sorbeterebanado.capital_humano.dto.CompetenciaAltaRequestDTO;
import com.sorbeterebanado.capital_humano.dto.CompetenciaAltaResponseDTO;
import com.sorbeterebanado.capital_humano.dto.FactorAltaRequestDTO;
import com.sorbeterebanado.capital_humano.dto.FactorAltaResponseDTO;
import com.sorbeterebanado.capital_humano.exception.RecursoNoEncontradoException;
import com.sorbeterebanado.capital_humano.exception.ReglaNegocioException;
import com.sorbeterebanado.capital_humano.exception.ValidacionNegocioException;
import com.sorbeterebanado.capital_humano.repository.dao.AuditoriaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.CompetenciaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.ConsultorDAO;

/**
 * Servicio encargado de gestionar las competencias del sistema,
 * incluyendo su alta junto con sus factores asociados y los
 * correspondientes registros de auditoría.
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
         * @param consultorDAO   DAO encargado de recuperar los consultores.
         * @param auditoriaDAO   DAO encargado de registrar las operaciones auditadas.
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
         * Registra una nueva competencia activa junto con sus factores asociados
         * y genera los correspondientes registros de auditoría.
         *
         * @param datos         datos validados de la competencia y sus factores.
         * @param usuarioIdLdap identificador LDAP del consultor autenticado.
         * @return datos de la competencia y sus factores registrados,
         *         incluyendo sus identificadores generados.
         * @throws ValidacionNegocioException   si no se informó el consultor.
         * @throws RecursoNoEncontradoException si el consultor no existe.
         * @throws ReglaNegocioException        si ya existe una competencia activa
         *                                      con el mismo nombre o se repiten nombres
         *                                      entre los factores.
         * @throws IllegalStateException        si no se pudo registrar la competencia,
         *                                      sus factores o sus auditorías.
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

                agregarFactores(nuevaCompetencia, datos.factores());

                if (!competenciaDAO.insertar(nuevaCompetencia)
                                || nuevaCompetencia.getId() == null) {

                        throw new IllegalStateException(
                                        "No se pudo registrar la competencia.");
                }

                registrarAuditoria(
                                ldapConsultor,
                                TipoOperacionAuditoria.ALTA,
                                EntidadAuditable.COMPETENCIA,
                                nuevaCompetencia.getId());

                List<FactorAltaResponseDTO> factoresRegistrados = new ArrayList<>();

                for (Factor factor : nuevaCompetencia.getFactores()) {

                        if (factor.getId() == null) {
                                throw new IllegalStateException(
                                                "No se pudo registrar uno de los factores.");
                        }

                        registrarAuditoria(
                                        ldapConsultor,
                                        TipoOperacionAuditoria.ALTA,
                                        EntidadAuditable.FACTOR,
                                        factor.getId());

                        factoresRegistrados.add(new FactorAltaResponseDTO(
                                        factor.getId(),
                                        factor.getNombre(),
                                        factor.getDescripcion(),
                                        factor.getNroOrden()));
                }

                return new CompetenciaAltaResponseDTO(
                                nuevaCompetencia.getId(),
                                nuevaCompetencia.getNombre(),
                                nuevaCompetencia.getDescripcion(),
                                factoresRegistrados);
        }

        /**
         * Valida los nombres de los factores y los incorpora a la competencia,
         * asignando su número de orden según la posición en la lista recibida.
         *
         * @param competencia competencia a la que se asociarán los factores.
         * @param factores    datos validados de los factores a registrar.
         * @throws ReglaNegocioException si se repiten nombres entre los factores.
         */
        private void agregarFactores(
                        Competencia competencia,
                        List<FactorAltaRequestDTO> factores) {

                Set<String> nombresRegistrados = new HashSet<>();
                int nroOrden = 1;

                for (FactorAltaRequestDTO datosFactor : factores) {

                        String nombre = datosFactor.nombre().trim().replaceAll("\\s+", " ");
                        String descripcion = datosFactor.descripcion().trim();

                        String nombreComparacion = nombre.toLowerCase(Locale.ROOT);

                        if (!nombresRegistrados.add(nombreComparacion)) {
                                throw new ReglaNegocioException(
                                                "FACTOR_NOMBRE_DUPLICADO",
                                                "No puede haber factores con el mismo nombre dentro de una competencia.");
                        }

                        competencia.agregarFactor(
                                        nombre,
                                        descripcion,
                                        nroOrden);

                        nroOrden++;
                }
        }

        /**
         * Verifica que el consultor informado exista en el sistema.
         *
         * @param usuarioIdLdap identificador LDAP del consultor autenticado.
         * @return identificador LDAP del consultor recuperado.
         * @throws ValidacionNegocioException   si el identificador no fue informado.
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
         * Registra una operación realizada sobre una competencia o un factor.
         *
         * @param usuarioIdLdap         identificador LDAP del consultor responsable.
         * @param operacion             tipo de operación realizada.
         * @param entidadAfectada       tipo de entidad sobre la que se realizó la
         *                              operación.
         * @param codigoEntidadAfectada identificador de la entidad afectada.
         * @throws IllegalStateException si no se pudo registrar la auditoría.
         */
        private void registrarAuditoria(
                        String usuarioIdLdap,
                        TipoOperacionAuditoria operacion,
                        EntidadAuditable entidadAfectada,
                        Long codigoEntidadAfectada) {

                Auditoria auditoria = Auditoria.builder()
                                .fechaHora(LocalDateTime.now())
                                .usuarioIdLdap(usuarioIdLdap)
                                .operacion(operacion)
                                .entidadAfectada(entidadAfectada)
                                .codigoEntidadAfectada(codigoEntidadAfectada)
                                .build();

                if (!auditoriaDAO.insertar(auditoria)) {
                        throw new IllegalStateException(
                                        "No se pudo registrar la auditoría de la operación.");
                }
        }

}
