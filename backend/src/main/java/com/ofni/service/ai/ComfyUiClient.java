package com.ofni.service.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.springframework.http.HttpStatus.*;

/**
 * Cliente para la API HTTP de ComfyUI (puerto 8188).
 *
 * Endpoints:
 *   POST /prompt         - encolar workflow (JSON string)
 *   GET  /history/{id}   - consultar estado y outputs
 *   GET  /view?filename= - descargar imagen generada
 *   GET  /system_stats   - health check
 */
@Component
public class ComfyUiClient {

    private static final Logger log = LoggerFactory.getLogger(ComfyUiClient.class);

    private final RestClient restClient;
    private final String baseUrl;
    private final String clientId;

    public ComfyUiClient(@Value("${app.ai.image.base-url:http://comfyui:8188}") String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.restClient = RestClient.create(this.baseUrl);
        this.clientId = UUID.randomUUID().toString();
    }

    /**
     * Encola un workflow en ComfyUI y devuelve el promptId.
     */
    public CompletableFuture<String> queuePrompt(String workflowJson) {
        var body = new LinkedHashMap<String, Object>();
        var promptMap = new LinkedHashMap<String, Object>();
        promptMap.put("workflow_json", workflowJson);
        promptMap.put("client_id", clientId);
        body.put("prompt", promptMap);

        try {
            var response = restClient.post()
                .uri("/prompt")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new ResponseStatusException(
                        INTERNAL_SERVER_ERROR,
                        "ComfyUI error: " + res.getStatusCode() + " " + res.getStatusText()
                    );
                })
                .toEntity(Map.class)
                .getBody();

            if (response == null || !response.containsKey("prompt_id")) {
                throw new ResponseStatusException(INTERNAL_SERVER_ERROR,
                    "ComfyUI no devolvió prompt_id");
            }

            return CompletableFuture.completedFuture((String) response.get("prompt_id"));
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR,
                "Error comunicando con ComfyUI: " + e.getMessage());
        }
    }

    /**
     * Espera a que ComfyUI termine de procesar el prompt (polling cada 3s, máximo 3 min).
     */
    public String waitForCompletion(String promptId) throws InterruptedException {
        var maxWait = 180_000;
        var polled = 0;
        var interval = 3000;

        while (polled < maxWait) {
            Thread.sleep(interval);
            polled += interval;

            try {
                var history = restClient.get()
                    .uri("/history/" + promptId)
                    .retrieve()
                    .toEntity(Map.class)
                    .getBody();

                if (history != null && history.containsKey(promptId)) {
                    var entry = (Map<String, Object>) history.get(promptId);
                    var status = (Map<String, Object>) entry.get("status");
                    if (status != null) {
                        var statusText = (String) status.get("status_text");
                        if ("success".equals(statusText)) {
                            return promptId;
                        }
                        if ("error".equals(statusText) || "failed".equals(statusText)) {
                            var messages = status.get("messages");
                            throw new RuntimeException("ComfyUI falló: " + messages);
                        }
                    }
                }
            } catch (ResponseStatusException e) {
                // Si el history aún no existe, seguiremos esperando
                if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                    continue;
                }
                throw e;
            }
        }
        throw new RuntimeException("Timeout esperando resultado de ComfyUI");
    }

    /**
     * Descarga la imagen de salida generada por ComfyUI.
     */
    public byte[] getOutputImage(String promptId) {
        try {
            var history = restClient.get()
                .uri("/history/" + promptId)
                .retrieve()
                .toEntity(Map.class)
                .getBody();

            if (history == null || !history.containsKey(promptId)) {
                throw new RuntimeException("No hay historial para el prompt " + promptId);
            }

            var entry = (Map<String, Object>) history.get(promptId);
            var outputs = (Map<String, Object>) entry.get("outputs");

            if (outputs == null) {
                throw new RuntimeException("No hay outputs en el historial");
            }

            for (var nodeEntry : outputs.entrySet()) {
                var nodeOutput = (Map<String, Object>) nodeEntry.getValue();
                var images = (List<Map<String, String>>) nodeOutput.get("images");
                if (images != null && !images.isEmpty()) {
                    var imageInfo = images.get(0);
                    var filename = imageInfo.get("filename");
                    var subfolder = (String) imageInfo.getOrDefault("subfolder", "");
                    var type = (String) imageInfo.getOrDefault("type", "output");

                    var imageBytes = downloadImage(filename, subfolder, type);
                    if (imageBytes != null && imageBytes.length > 0) {
                        return imageBytes;
                    }
                }
            }

            throw new RuntimeException("No se encontró imagen generada en el historial");
        } catch (Exception e) {
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR,
                "Error descargando imagen de ComfyUI: " + e.getMessage());
        }
    }

    private byte[] downloadImage(String filename, String subfolder, String type) {
        var uri = baseUrl + "/view?filename=" + filename
            + "&type=" + type
            + (subfolder != null && !subfolder.isEmpty() ? "&subfolder=" + subfolder : "");

        try {
            var response = restClient.get()
                .uri(uri)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new ResponseStatusException(
                        INTERNAL_SERVER_ERROR,
                        "Error descargando imagen: " + res.getStatusCode()
                    );
                })
                .toEntity(byte[].class)
                .getBody();
            return response != null ? response : new byte[0];
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR,
                "Error descargando imagen: " + e.getMessage());
        }
    }

    /**
     * Health check: ComfyUI responde en /system_stats
     */
    public boolean isReachable() {
        try {
            var response = restClient.get()
                .uri("/system_stats")
                .retrieve()
                .toEntity(String.class)
                .getBody();
            return response != null && !response.isBlank();
        } catch (Exception e) {
            log.debug("ComfyUI no alcanzable: {}", e.getMessage());
            return false;
        }
    }
}
