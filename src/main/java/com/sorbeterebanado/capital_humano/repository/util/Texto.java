package com.sorbeterebanado.capital_humano.repository.util;

/// Utilidades de texto para armar filtros de búsqueda en PostgreSQL.
public final class Texto {

    private Texto() {
    }

    /**
     * Indica si un texto es {@code null} o está compuesto solo por espacios.
     *
     * @param texto texto a evaluar.
     * @return {@code true} si no aporta ningún criterio de búsqueda.
     */
    public static boolean esVacio(String texto) {
        return texto == null || texto.isBlank();
    }

    /**
     * Quita espacios al inicio y al final.
     *
     * @param texto texto a normalizar (puede ser {@code null}).
     * @return el texto sin espacios en los extremos, o {@code null} si era {@code null}.
     */
    public static String normalizar(String texto) {
        return texto == null ? null : texto.strip();
    }

    /**
     * Arma el patrón para una búsqueda "contiene" con {@code LIKE}.
     *
     * @param texto texto a buscar (puede ser {@code null} o vacío).
     * @return {@code %texto%} escapado, o {@code %%} (coincide con todo) si no hay texto.
     */
    public static String patronContiene(String texto) {
        if (esVacio(texto)) {
            return "%%";
        }
        String escapado = texto.strip()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escapado + "%";
    }
}
