package com.sorbeterebanado.capital_humano.dto;

/** Motivo por el que un cuestionario quedó cerrado, con el mensaje que ve el candidato. */
public enum MotivoCierre {
    TIEMPO_ACTIVO_VENCIDO("El plazo para comenzar el cuestionario venció. Quedó registrado como «Sin contestar»."),
    TIEMPO_EN_PROCESO_VENCIDO("El tiempo máximo de resolución se agotó. El cuestionario quedó registrado como «Incompleto»."),
    ACCESOS_AGOTADOS("Se utilizaron todos los ingresos permitidos. El cuestionario quedó registrado como «Incompleto»."),
    CUESTIONARIO_COMPLETADO("Este cuestionario ya fue completado y no admite nuevos ingresos.");

    private final String mensaje;

    MotivoCierre(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getMensaje() {
        return mensaje;
    }
}
