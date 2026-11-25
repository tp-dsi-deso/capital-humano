package com.sorbeterebanado.capital_humano.dto;

//resumen de un puesto en la lista de puestos
public record PuestoOrdenMeritoDTO(
        Long codigo,
        String nombre,
        String empresa,
        int cantidadCandidatos,
        int cantidadEvaluacionesCompletas) {
}
