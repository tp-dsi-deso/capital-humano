package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.AccionImportacion;
import com.sorbeterebanado.capital_humano.domain.Candidato;
import com.sorbeterebanado.capital_humano.dto.CandidatoImportadoResponseDTO;
import com.sorbeterebanado.capital_humano.dto.ResultadoImportacionResponseDTO;
import com.sorbeterebanado.capital_humano.exception.ValidacionNegocioException;
import com.sorbeterebanado.capital_humano.repository.CandidatoRepository;
import com.sorbeterebanado.capital_humano.service.ClasificadorCandidatos.Operacion;
import com.sorbeterebanado.capital_humano.service.LectorCsvCandidatos.ContenidoCsv;
import com.sorbeterebanado.capital_humano.service.ValidadorFilasCandidatos.DatosFila;
import com.sorbeterebanado.capital_humano.service.ValidadorFilasCandidatos.ErrorFila;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Servicio del CU 006 - Importar Candidatos. Orquesta la
 * importación del CSV exportado por el sistema de gestión de candidatos y CV,
 * tomando el {@code nroCandidato} como clave de identidad.
 * <p>
 * Flujo: (1) {@link LectorCsvCandidatos} valida los errores de entrada
 * bloqueantes y lee el archivo; (2) {@link ValidadorFilasCandidatos} valida
 * todas las filas acumulando errores {@code "Fila X: motivo"}; (3)
 * {@link ClasificadorCandidatos} compara cada fila valida contra lo almacenado
 * y decide la acción a realizar por cada una.
 * <p>
 * Este gestor persiste de forma atómica y arma la estadística. Si hay al
 * menos un error de fila no se persiste nada y se lanza
 * {@link ValidacionNegocioException} con la lista completa de errores.
 */
@Service
public class GestorImportacionCandidatos {
    private final LectorCsvCandidatos lector;
    private final ValidadorFilasCandidatos validador;
    private final ClasificadorCandidatos clasificador;
    private final CandidatoRepository candidatoRepository;

    /**
     * Crea el gestor con sus dependencias.
     *
     * @param lector              lector que valida la entrada y parsea el CSV.
     * @param validador           validador de las filas del CSV.
     * @param clasificador        clasificador de filas contra los candidatos existentes.
     * @param candidatoRepository repositorio de candidatos usado para persistir la importación.
     */
    public GestorImportacionCandidatos(LectorCsvCandidatos lector, ValidadorFilasCandidatos validador,
            ClasificadorCandidatos clasificador, CandidatoRepository candidatoRepository) {
        this.lector = lector;
        this.validador = validador;
        this.clasificador = clasificador;
        this.candidatoRepository = candidatoRepository;
    }

    /**
     * Importa el CSV de candidatos. Es atómico: si alguna fila es inválida no se
     * persiste ningún cambio.
     *
     * @param archivo archivo CSV subido por el consultor (con cabecera en la primera fila y separador {@code ;}).
     * @return estadística (creados, actualizados, eliminados, sin cambios) y detalle de todos los
     *         candidatos procesados con su acción.
     * @throws ValidacionNegocioException si hay un error de entrada o si una o más filas incumplen las reglas
     *                                    del CU 006.
     */
    @Transactional
    public ResultadoImportacionResponseDTO importar(MultipartFile archivo) {
        ContenidoCsv csv = lector.leer(archivo);

        List<ErrorFila> errores = new ArrayList<>();
        List<DatosFila> filasValidas = validador.validarFilas(csv, errores);
        List<Operacion> operaciones = clasificador.clasificar(filasValidas, errores);

        if (!errores.isEmpty()) {
            List<String> mensajes = errores.stream()
                    .sorted(Comparator.comparingInt(ErrorFila::fila))
                    .map(ErrorFila::formatear)
                    .toList();
            long filasConError = errores.stream().map(ErrorFila::fila).distinct().count();
            throw new ValidacionNegocioException(
                    "El archivo contiene errores en %d fila(s). No se importó ningún candidato.".formatted(filasConError),
                    mensajes);
        }
        return aplicar(operaciones);
    }

    /**
     * Persiste las operaciones (altas, actualizaciones y bajas lógicas; las filas sin
     * cambios no se tocan) y arma la estadística. Solo se invoca cuando no hay errores.
     *
     * @param operaciones operaciones decididas para todas las filas.
     * @return contadores y detalle de los candidatos procesados (creados, actualizados, eliminados y sin cambios).
     */
    private ResultadoImportacionResponseDTO aplicar(List<Operacion> operaciones) {
        int creados = 0;
        int actualizados = 0;
        int eliminados = 0;
        int sinCambios = 0;
        List<Candidato> aGuardar = new ArrayList<>();
        List<CandidatoImportadoResponseDTO> detalle = new ArrayList<>();

        for (Operacion op : operaciones) {
            DatosFila d = op.datos();
            Candidato candidato = op.existente();
            if (op.accion() != AccionImportacion.SIN_CAMBIOS) {
                if (candidato == null) {
                    candidato = new Candidato();
                    candidato.setNro(d.nroCandidato());
                    candidato.setTipoDoc(d.tipoDocumento());
                    candidato.setNroDoc(d.nroDocumento());
                    candidato.setFechaNacimiento(d.fechaNacimiento());
                }
                copiarCamposModificables(candidato, d);
                aGuardar.add(candidato);
            }

            switch (op.accion()) {
                case CREADO -> creados++;
                case ACTUALIZADO -> actualizados++;
                case ELIMINADO -> eliminados++;
                case SIN_CAMBIOS -> sinCambios++;
            }
            detalle.add(new CandidatoImportadoResponseDTO(candidato.getNro(), candidato.getApellido(),
                    candidato.getNombre(), candidato.getTipoDoc(), candidato.getNroDoc(), candidato.getEmail(),
                    op.accion()));
        }
        candidatoRepository.saveAll(aGuardar);
        candidatoRepository.flush();
        return new ResultadoImportacionResponseDTO(creados, actualizados, eliminados, sinCambios, detalle);
    }

    /**
     * Copia al candidato los campos que el CSV puede modificar (no incluye los campos clave).
     *
     * @param candidato entidad a modificar.
     * @param datos     datos validados de la fila.
     */
    private void copiarCamposModificables(Candidato candidato, DatosFila datos) {
        candidato.setApellido(datos.apellido());
        candidato.setNombre(datos.nombre());
        candidato.setGenero(datos.genero());
        candidato.setNacionalidad(datos.nacionalidad());
        candidato.setEmail(datos.email());
        candidato.setEscolaridad(datos.escolaridad());
        candidato.setEliminado(datos.eliminado());
    }
}
