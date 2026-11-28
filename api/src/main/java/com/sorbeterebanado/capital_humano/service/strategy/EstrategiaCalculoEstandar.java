package com.sorbeterebanado.capital_humano.service.strategy;

import com.sorbeterebanado.capital_humano.domain.Opcion;
import com.sorbeterebanado.capital_humano.domain.PuestoCompetencia;
import com.sorbeterebanado.capital_humano.domain.Respuesta;
import com.sorbeterebanado.capital_humano.domain.ResultadoCompetencia;
import com.sorbeterebanado.capital_humano.domain.ResultadoFactor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cálculo estándar:
 * <ul>
 *   <li>factor = suma(ponderaciones) / 2 (dos preguntas por factor);</li>
 *   <li>competencia = promedio de sus factores evaluados;</li>
 *   <li>global = promedio ponderado por {@code puntajeMinimo} (fallback a promedio simple si la suma de pesos es 0).</li>
 * </ul>
 * Todos los resultados se redondean a 2 decimales con HALF_UP.
 */
@Component
public class EstrategiaCalculoEstandar implements IEstrategiaCalculoPuntaje {

    private static final int ESCALA = 2;
    private static final BigDecimal PREGUNTAS_POR_FACTOR = BigDecimal.valueOf(2);

    @Override
    public BigDecimal calcularPuntajeFactor(List<Respuesta> respuestas) {
        BigDecimal suma = respuestas.stream()
                .map(Respuesta::getOpcionElegida)
                .map(EstrategiaCalculoEstandar::ponderacion)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return suma.divide(PREGUNTAS_POR_FACTOR, ESCALA, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calcularPuntajeCompetencia(List<ResultadoFactor> resultadosFactor) {
        return promedio(resultadosFactor.stream().map(ResultadoFactor::getPuntaje).toList());
    }

    @Override
    public BigDecimal calcularPuntajeCuestionario(List<ResultadoCompetencia> resultadosCompetencia,
            List<PuestoCompetencia> requisitosPuesto) {
        if (resultadosCompetencia.isEmpty()) {
            return BigDecimal.ZERO.setScale(ESCALA);
        }
        Map<Long, Integer> pesos = new HashMap<Long, Integer>();
        for (var req : requisitosPuesto) {
            pesos.merge(req.getCompetencia().getId(), req.getPuntajeMinimo() == null ? 0 : req.getPuntajeMinimo(),
                    Integer::sum);
        }
        BigDecimal sumaPesos = BigDecimal.ZERO;
        BigDecimal sumaPonderada = BigDecimal.ZERO;
        for (var rc : resultadosCompetencia) {
            BigDecimal peso = BigDecimal.valueOf(pesos.getOrDefault(rc.getCompetencia().getId(), 0));
            sumaPesos = sumaPesos.add(peso);
            sumaPonderada = sumaPonderada.add(rc.getPuntaje().multiply(peso));
        }
        if (sumaPesos.signum() == 0) { // guard clause: fallback a promedio simple
            return promedio(resultadosCompetencia.stream().map(ResultadoCompetencia::getPuntaje).toList());
        }
        return sumaPonderada.divide(sumaPesos, ESCALA, RoundingMode.HALF_UP);
    }

    private static BigDecimal promedio(List<BigDecimal> valores) {
        if (valores.isEmpty()) {
            return BigDecimal.ZERO.setScale(ESCALA);
        }
        BigDecimal suma = valores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return suma.divide(BigDecimal.valueOf(valores.size()), ESCALA, RoundingMode.HALF_UP);
    }

    private static BigDecimal ponderacion(Opcion opcion) {
        return opcion.getPonderacion() == null ? BigDecimal.ZERO : BigDecimal.valueOf(opcion.getPonderacion());
    }
}
