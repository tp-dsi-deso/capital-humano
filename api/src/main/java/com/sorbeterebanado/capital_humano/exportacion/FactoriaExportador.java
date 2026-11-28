package com.sorbeterebanado.capital_humano.exportacion;

import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Factoría encargada de resolver el implementador de exportación adecuado
 * según el {@link FormatoExportacion} solicitado.
 */
@Component
public class FactoriaExportador {

    private final Map<FormatoExportacion, IExportadorFormato> exportadores;

    /**
     * Registra los exportadores disponibles por formato.
     *
     * @param exportadores implementaciones disponibles de {@link IExportadorFormato}.
     */
    public FactoriaExportador(List<IExportadorFormato> exportadores) {
        Map<FormatoExportacion, IExportadorFormato> mapa = new EnumMap<>(FormatoExportacion.class);
        if (exportadores != null) {
            for (IExportadorFormato exportador : exportadores) {
                if (exportador != null && exportador.getFormato() != null) {
                    mapa.put(exportador.getFormato(), exportador);
                }
            }
        }
        this.exportadores = Map.copyOf(mapa);
    }

    /**
     * Obtiene el exportador correspondiente al formato indicado.
     *
     * @param formato formato de salida deseado.
     * @return implementación de {@link IExportadorFormato} para ese formato.
     * @throws IllegalArgumentException si el formato es nulo o no posee exportador
     *                                  registrado.
     */
    public IExportadorFormato obtenerExportador(FormatoExportacion formato) {
        if (formato == null) {
            throw new IllegalArgumentException("El formato de exportación es obligatorio.");
        }
        IExportadorFormato exportador = exportadores.get(formato);
        if (exportador == null) {
            throw new IllegalArgumentException(
                    "No existe un exportador registrado para el formato: " + formato);
        }
        return exportador;
    }
}