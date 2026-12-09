package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.AccionImportacion;
import com.sorbeterebanado.capital_humano.domain.Candidato;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.repository.CandidatoRepository;
import com.sorbeterebanado.capital_humano.service.ValidadorFilasCandidatos.DatosFila;
import com.sorbeterebanado.capital_humano.service.ValidadorFilasCandidatos.ErrorFila;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Clasificador del CU 006 - Importar Candidatos. Compara cada fila válida del
 * CSV con lo almacenado (usando {@code nroCandidato} como clave) y decide si
 * es un alta, una baja lógica, una actualización o no tiene cambios. También
 * registra como error las colisiones de documento, la modificación de campos
 * clave inmutables y la baja de candidatos con cuestionario en curso. No
 * modifica ninguna entidad ni persiste nada.
 */
@Component
public class ClasificadorCandidatos {
    private static final int TAMANO_LOTE = 1000;
    private static final Set<EstadoCuestionario> ESTADOS_EN_CURSO = EnumSet.of(EstadoCuestionario.ACTIVO,
            EstadoCuestionario.EN_PROCESO);

    private final CandidatoRepository candidatoRepository;

    /**
     * Crea el clasificador con sus dependencias.
     *
     * @param candidatoRepository repositorio de candidatos usado para consultar los existentes
     *                            (incluidos los dados de baja lógica) y sus cuestionarios en curso.
     */
    public ClasificadorCandidatos(CandidatoRepository candidatoRepository) {
        this.candidatoRepository = candidatoRepository;
    }

    /**
     * Operación decidida para una fila válida.
     *
     * @param datos     datos de la fila.
     * @param existente candidato actual de la base, o {@code null} si es un alta.
     * @param accion    acción a aplicar (incluida {@code SIN_CAMBIOS}).
     */
    record Operacion(DatosFila datos, Candidato existente, AccionImportacion accion) {
    }

    /**
     * Compara cada fila válida con la base y decide su operación: alta, baja,
     * actualización o sin cambios. Registra como error las colisiones de documento,
     * la modificación de campos clave y la baja de candidatos con cuestionario en curso.
     *
     * @param filas   filas válidas del archivo.
     * @param errores lista donde se acumulan los errores de fila.
     * @return operaciones decididas para las filas sin error.
     */
    List<Operacion> clasificar(List<DatosFila> filas, List<ErrorFila> errores) {
        Map<Long, Candidato> existentes = cargarExistentes(filas);
        List<Operacion> operaciones = new ArrayList<>();

        for (DatosFila datos : filas) {
            Candidato existente = existentes.get(datos.nroCandidato());
            if (existente == null) {
                candidatoRepository.buscarPorDocumento(datos.tipoDocumento(), datos.nroDocumento()).ifPresentOrElse(
                        otro -> errores.add(new ErrorFila(datos.fila(),
                                "el documento %s %s ya pertenece a otro candidato (Nro %d)"
                                .formatted(datos.tipoDocumento(), datos.nroDocumento(), otro.getNro()))),
                        () -> operaciones.add(new Operacion(datos, null, AccionImportacion.CREADO)));
                continue;
            }
            List<String> camposClave = camposClaveModificados(existente, datos);
            if (!camposClave.isEmpty()) {
                errores.add(new ErrorFila(datos.fila(),
                        "el candidato Nro %d ya existe y no se pueden modificar: %s"
                        .formatted(datos.nroCandidato(), String.join(", ", camposClave))));
                continue;
            }
            operaciones.add(new Operacion(datos, existente, determinarAccion(existente, datos)));
        }
        bloquearBajasConCuestionarioEnCurso(operaciones, errores);
        return operaciones;
    }

    /**
     * Carga de la base, incluidos los dados de baja lógica, los candidatos cuyo
     * Nro candidato figura en el archivo.
     *
     * @param filas filas válidas del archivo.
     * @return candidatos existentes indexados por Nro candidato.
     */
    private Map<Long, Candidato> cargarExistentes(List<DatosFila> filas) {
        List<Long> ids = filas.stream().map(DatosFila::nroCandidato).toList();
        Map<Long, Candidato> existentes = new HashMap<>();
        for (List<Long> lote : partir(ids)) {
            candidatoRepository.findAllById(lote).forEach(c -> existentes.put(c.getNro(), c));
        }
        return existentes;
    }

    /**
     * Detecta qué campos clave inmutables (tipo y número de documento, fecha de
     * nacimiento) difieren entre el CSV y el candidato almacenado.
     *
     * @param existente candidato almacenado.
     * @param datos     datos de la fila.
     * @return nombres de los campos clave modificados; vacío si ninguno varía.
     */
    private List<String> camposClaveModificados(Candidato existente, DatosFila datos) {
        List<String> modificados = new ArrayList<>();
        if (existente.getTipoDoc() == null || !existente.getTipoDoc().equalsIgnoreCase(datos.tipoDocumento())) {
            modificados.add("tipo de documento");
        }
        if (!Objects.equals(existente.getNroDoc(), datos.nroDocumento())) {
            modificados.add("número de documento");
        }
        if (!Objects.equals(existente.getFechaNacimiento(), datos.fechaNacimiento())) {
            modificados.add("fecha de nacimiento");
        }
        return modificados;
    }

    /**
     * Decide la acción para un candidato existente cuyos campos clave no cambian.
     *
     * @param existente candidato almacenado.
     * @param datos     datos de la fila.
     * @return {@code ELIMINADO} si pasa de activo a eliminado; {@code ACTUALIZADO} si cambia
     *         algún otro campo; {@code SIN_CAMBIOS} si no hay cambios.
     */
    private AccionImportacion determinarAccion(Candidato existente, DatosFila datos) {
        if (!existente.isEliminado() && datos.eliminado()) {
            return AccionImportacion.ELIMINADO;
        }
        return hayCambios(existente, datos) ? AccionImportacion.ACTUALIZADO : AccionImportacion.SIN_CAMBIOS;
    }

    /**
     * Indica si algún campo modificable del candidato difiere de lo informado en el CSV.
     *
     * @param existente candidato almacenado.
     * @param datos     datos de la fila.
     * @return {@code true} si cambia apellido, nombre, género, nacionalidad, email, escolaridad o eliminado.
     */
    private boolean hayCambios(Candidato existente, DatosFila datos) {
        return !Objects.equals(existente.getApellido(), datos.apellido())
                || !Objects.equals(existente.getNombre(), datos.nombre())
                || !Objects.equals(existente.getGenero(), datos.genero())
                || !Objects.equals(ValidadorFilasCandidatos.vacioANull(existente.getNacionalidad()), datos.nacionalidad())
                || !Objects.equals(ValidadorFilasCandidatos.vacioANull(existente.getEmail()), datos.email())
                || !Objects.equals(ValidadorFilasCandidatos.vacioANull(existente.getEscolaridad()), datos.escolaridad())
                || existente.isEliminado() != datos.eliminado();
    }

    /**
     * Registra error en las filas que dan de baja a un candidato con cuestionario
     * en curso (estado ACTIVO o EN_PROCESO).
     *
     * @param operaciones operaciones decididas.
     * @param errores     lista donde se acumulan los errores de fila.
     */
    private void bloquearBajasConCuestionarioEnCurso(List<Operacion> operaciones, List<ErrorFila> errores) {
        List<Operacion> bajas = operaciones.stream()
                .filter(o -> o.accion() == AccionImportacion.ELIMINADO)
                .toList();
        List<Long> ids = bajas.stream().map(o -> o.datos().nroCandidato()).toList();
        Set<Long> bloqueados = new HashSet<>();
        for (List<Long> lote : partir(ids)) {
            bloqueados.addAll(candidatoRepository.buscarIdsConCuestionarioEnEstados(lote, ESTADOS_EN_CURSO));
        }
        for (Operacion baja : bajas) {
            if (bloqueados.contains(baja.datos().nroCandidato())) {
                errores.add(new ErrorFila(baja.datos().fila(),
                        "el candidato Nro %d tiene un cuestionario en curso y no puede eliminarse"
                        .formatted(baja.datos().nroCandidato())));
            }
        }
    }

    /**
     * Parte una lista en lotes para no superar el límite de parámetros de las consultas {@code IN}.
     *
     * @param elementos lista completa.
     * @param <T>       tipo de los elementos.
     * @return sublistas de hasta {@value #TAMANO_LOTE} elementos.
     */
    private static <T> List<List<T>> partir(List<T> elementos) {
        List<List<T>> lotes = new ArrayList<>();
        for (int i = 0; i < elementos.size(); i += TAMANO_LOTE) {
            lotes.add(elementos.subList(i, Math.min(i + TAMANO_LOTE, elementos.size())));
        }
        return lotes;
    }
}
