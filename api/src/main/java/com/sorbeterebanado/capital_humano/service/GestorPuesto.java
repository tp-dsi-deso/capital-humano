
package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.Auditoria;
import com.sorbeterebanado.capital_humano.domain.Competencia;
import com.sorbeterebanado.capital_humano.domain.Consultor;
import com.sorbeterebanado.capital_humano.domain.Empresa;
import com.sorbeterebanado.capital_humano.domain.EntidadAuditable;
import com.sorbeterebanado.capital_humano.domain.Puesto;
import com.sorbeterebanado.capital_humano.domain.PuestoCompetencia;
import com.sorbeterebanado.capital_humano.domain.TipoOperacionAuditoria;
import com.sorbeterebanado.capital_humano.dto.EmpresaResponseDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoAltaRequestDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoAltaResponseDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoCompetenciaAltaRequestDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoCompetenciaAltaResponseDTO;
import com.sorbeterebanado.capital_humano.exception.RecursoNoEncontradoException;
import com.sorbeterebanado.capital_humano.exception.ReglaNegocioException;
import com.sorbeterebanado.capital_humano.exception.ValidacionNegocioException;
import com.sorbeterebanado.capital_humano.repository.dao.AuditoriaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.CompetenciaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.ConsultorDAO;
import com.sorbeterebanado.capital_humano.repository.dao.EmpresaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.PuestoDAO;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Servicio encargado de gestionar los puestos del sistema,
 * incluyendo su alta junto con sus competencias requeridas
 * y el correspondiente registro de auditoría.
 */
@Service
public class GestorPuesto {

    private final PuestoDAO puestoDAO;
    private final EmpresaDAO empresaDAO;
    private final CompetenciaDAO competenciaDAO;
    private final ConsultorDAO consultorDAO;
    private final AuditoriaDAO auditoriaDAO;

    /**
     * Crea el gestor con sus dependencias de acceso a datos.
     *
     * @param puestoDAO DAO encargado de la persistencia de puestos.
     * @param empresaDAO DAO encargado de recuperar las empresas.
     * @param competenciaDAO DAO encargado de recuperar las competencias.
     * @param consultorDAO DAO encargado de recuperar los consultores.
     * @param auditoriaDAO DAO encargado de registrar las operaciones auditadas.
     */
    public GestorPuesto(
            PuestoDAO puestoDAO,
            EmpresaDAO empresaDAO,
            CompetenciaDAO competenciaDAO,
            ConsultorDAO consultorDAO,
            AuditoriaDAO auditoriaDAO) {

        this.puestoDAO = puestoDAO;
        this.empresaDAO = empresaDAO;
        this.competenciaDAO = competenciaDAO;
        this.consultorDAO = consultorDAO;
        this.auditoriaDAO = auditoriaDAO;
    }

    /**
     * Registra un nuevo puesto activo junto con sus competencias
     * requeridas y genera el correspondiente registro de auditoría.
     *
     * @param datos datos validados del puesto y sus competencias.
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @return datos del puesto registrado, su empresa y sus competencias.
     * @throws ValidacionNegocioException si no se informó el consultor.
     * @throws RecursoNoEncontradoException si no existe el consultor,
     *         la empresa o alguna de las competencias seleccionadas,
     *         o si la empresa o alguna competencia está eliminada.
     * @throws ReglaNegocioException si ya existe un puesto activo
     *         con el mismo nombre en la empresa o se repiten competencias.
     * @throws IllegalStateException si no se pudo registrar el puesto
     *         o su auditoría.
     */
    @Transactional
    public PuestoAltaResponseDTO registrar(
            PuestoAltaRequestDTO datos,
            String usuarioIdLdap) {

        String ldapConsultor = validarConsultor(usuarioIdLdap);

        String nombre = datos.nombre().trim().replaceAll("\\s+", " ");
        String descripcion = datos.descripcion().trim();

        Empresa empresa = empresaDAO.buscarPorId(datos.empresaId());

        if (empresa == null) {
            throw new RecursoNoEncontradoException(
                    "No se encontró la empresa seleccionada.");
        }

        if (puestoDAO.existePuestoActivo(nombre, empresa.getId())) {
            throw new ReglaNegocioException(
                    "PUESTO_NOMBRE_DUPLICADO",
                    "Ya existe un puesto con ese nombre en la empresa seleccionada.");
        }

        Puesto nuevoPuesto = Puesto.builder()
                .nombre(nombre)
                .descripcion(descripcion)
                .empresa(empresa)
                .build();

        agregarCompetencias(nuevoPuesto, datos.competencias());

        if (!puestoDAO.insertar(nuevoPuesto)) {
            throw new IllegalStateException(
                    "No se pudo registrar el puesto.");
        }

        registrarAuditoria(
                ldapConsultor,
                TipoOperacionAuditoria.ALTA,
                nuevoPuesto.getId());

        return construirResponseDTO(nuevoPuesto);
    }

    /**
     * Recupera las empresas activas disponibles para el alta de un puesto.
     *
     * @return lista de empresas activas ordenadas por nombre.
     */
    @Transactional(readOnly = true)
    public List<EmpresaResponseDTO> listarEmpresas() {

        return empresaDAO.buscarTodos().stream()
                .map(empresa -> new EmpresaResponseDTO(
                        empresa.getId(),
                        empresa.getNombre()))
                .toList();
    }

    /**
     * Valida las competencias seleccionadas y las asocia al puesto
     * con sus correspondientes puntajes mínimos.
     *
     * @param puesto puesto al que se asociarán las competencias.
     * @param competencias datos validados de las competencias seleccionadas.
     * @throws ReglaNegocioException si se repiten competencias.
     * @throws RecursoNoEncontradoException si alguna competencia
     *         no existe o está eliminada.
     */
    private void agregarCompetencias(
            Puesto puesto,
            List<PuestoCompetenciaAltaRequestDTO> competencias) {

        Set<Long> competenciasRegistradas = new HashSet<>();

        for (PuestoCompetenciaAltaRequestDTO datosCompetencia : competencias) {

            Long competenciaId = datosCompetencia.competenciaId();

            if (!competenciasRegistradas.add(competenciaId)) {
                throw new ReglaNegocioException(
                        "PUESTO_COMPETENCIA_DUPLICADA",
                        "No puede haber competencias repetidas dentro de un puesto.");
            }

            Competencia competencia =
                    competenciaDAO.buscarPorId(competenciaId);

            if (competencia == null) {
                throw new RecursoNoEncontradoException(
                        "No se encontró la competencia con identificador "
                                + competenciaId + ".");
            }

            puesto.agregarCompetencia(
                    competencia,
                    datosCompetencia.puntajeMinimo());
        }
    }

    /**
     * Construye el DTO de salida a partir del puesto registrado,
     * su empresa y sus competencias requeridas.
     *
     * @param puesto puesto registrado.
     * @return datos del puesto registrado.
     */
    private PuestoAltaResponseDTO construirResponseDTO(Puesto puesto) {

        EmpresaResponseDTO empresa = new EmpresaResponseDTO(
                puesto.getEmpresa().getId(),
                puesto.getEmpresa().getNombre());

        List<PuestoCompetenciaAltaResponseDTO> competencias =
                new ArrayList<>();

        for (PuestoCompetencia requisito : puesto.getCompetencias()) {

            competencias.add(new PuestoCompetenciaAltaResponseDTO(
                    requisito.getCompetencia().getId(),
                    requisito.getCompetencia().getNombre(),
                    requisito.getPuntajeMinimo()));
        }

        return new PuestoAltaResponseDTO(
                puesto.getId(),
                puesto.getNombre(),
                puesto.getDescripcion(),
                empresa,
                competencias);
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

        Consultor consultor =
                consultorDAO.buscarPorIdLdap(ldapNormalizado);

        if (consultor == null) {
            throw new RecursoNoEncontradoException(
                    "No se encontró el consultor autenticado.");
        }

        return consultor.getUsuarioIdLdap();
    }

    /**
     * Registra una operación realizada sobre un puesto.
     *
     * @param usuarioIdLdap identificador LDAP del consultor responsable.
     * @param operacion tipo de operación realizada.
     * @param puestoId identificador del puesto afectado.
     * @throws IllegalStateException si no se pudo registrar la auditoría.
     */
    private void registrarAuditoria(
            String usuarioIdLdap,
            TipoOperacionAuditoria operacion,
            Long puestoId) {

        Auditoria auditoria = Auditoria.builder()
                .fechaHora(LocalDateTime.now())
                .usuarioIdLdap(usuarioIdLdap)
                .operacion(operacion)
                .entidadAfectada(EntidadAuditable.PUESTO)
                .codigoEntidadAfectada(puestoId)
                .build();

        if (!auditoriaDAO.insertar(auditoria)) {
            throw new IllegalStateException(
                    "No se pudo registrar la auditoría de la operación.");
        }
    }
}

