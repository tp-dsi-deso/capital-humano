package com.sorbeterebanado.capital_humano.integration.ia;

import com.sorbeterebanado.capital_humano.exception.ServicioIAException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Cliente encargado de la comunicación HTTP con la API de Gemini.
 */
@Component
public class ServicioExternoIA {

    private static final String URL_BASE =
            "https://generativelanguage.googleapis.com/v1beta/models/";

    private static final String MENSAJE_ERROR =
            "Ocurrió un error al comunicarse con el servicio de IA. "
                    + "Intente nuevamente más tarde.";

    private final String apiKey;
    private final String modelo;
    private final HttpClient clienteHttp;
    private final JsonMapper jsonMapper;

    /**
     * Inicializa el cliente del servicio externo.
     *
     * @param apiKey credencial configurada para Gemini.
     * @param modelo modelo de inteligencia artificial seleccionado.
     * @param jsonMapper componente de procesamiento JSON.
     */
    public ServicioExternoIA(
            @Value("${gemini.api.key}") String apiKey,
            @Value("${gemini.api.model}") String modelo,
            JsonMapper jsonMapper) {

        this.apiKey = apiKey;
        this.modelo = modelo;
        this.jsonMapper = jsonMapper;

        this.clienteHttp = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /**
     * Envía un prompt a Gemini y recupera el contenido generado.
     *
     * @param prompt instrucciones para la inteligencia artificial.
     * @param esquemaJson estructura esperada de la respuesta.
     * @return contenido JSON generado por Gemini.
     * @throws ServicioIAException si no se puede obtener una respuesta válida.
     */
    public String generarContenido(
            String prompt,
            JsonNode esquemaJson) {

        if (apiKey.isBlank()) {
            throw new ServicioIAException(
                    "El servicio de inteligencia artificial no está configurado.");
        }

        try {
            Map<String, Object> cuerpo = Map.of(
                    "contents", List.of(
                            Map.of("parts", List.of(
                                    Map.of("text", prompt)
                            ))
                    ),
                    "generationConfig", Map.of(
                            "responseMimeType", "application/json",
                            "responseJsonSchema", esquemaJson,
                            "maxOutputTokens", 4096
                    )
            );

            String cuerpoJson = jsonMapper.writeValueAsString(cuerpo);

            HttpRequest solicitud = HttpRequest.newBuilder()
                    .uri(URI.create(URL_BASE + modelo + ":generateContent"))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(cuerpoJson))
                    .build();

            HttpResponse<String> respuesta = clienteHttp.send(
                    solicitud,
                    HttpResponse.BodyHandlers.ofString());

            if (respuesta.statusCode() == 429) {
                throw new ServicioIAException(
                        "El servicio de IA alcanzó su límite de solicitudes. "
                                + "Intente nuevamente más tarde.");
            }

            if (respuesta.statusCode() != 200) {
                throw new ServicioIAException(MENSAJE_ERROR);
            }

            return extraerContenido(respuesta.body());

        } catch (InterruptedException ex) {

            Thread.currentThread().interrupt();
            throw new ServicioIAException(MENSAJE_ERROR);

        } catch (IOException | JacksonException | IllegalArgumentException ex) {

            throw new ServicioIAException(MENSAJE_ERROR);
        }
    }

    /**
     * Extrae el contenido generado de la respuesta de Gemini.
     *
     * @param respuestaJson respuesta completa del servicio externo.
     * @return texto JSON generado por el modelo.
     * @throws ServicioIAException si la generación está incompleta o vacía.
     */
    private String extraerContenido(String respuestaJson) {

        JsonNode respuesta = jsonMapper.readTree(respuestaJson);
        JsonNode candidato = respuesta.path("candidates").path(0);

        if (!"STOP".equals(candidato.path("finishReason").stringValue())) {
            throw new ServicioIAException(
                    "El servicio de IA no pudo completar la generación.");
        }

        JsonNode partes = candidato.path("content").path("parts");

        StringBuilder contenido = new StringBuilder();

        for (JsonNode parte : partes) {

            if (!parte.path("thought").asBoolean(false)
                    && parte.path("text").isString()) {

                contenido.append(parte.path("text").stringValue());
            }
        }

        if (contenido.toString().isBlank()) {
            throw new ServicioIAException(
                    "El servicio de IA devolvió una respuesta vacía.");
        }

        return contenido.toString();
    }
}