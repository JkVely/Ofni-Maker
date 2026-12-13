package com.ofni.service;

import com.ofni.config.UploadProperties;
import com.ofni.dto.OutfitResponse;
import com.ofni.model.AiModelInfo;
import com.ofni.model.ModelType;
import com.ofni.service.ai.ComfyUiClient;
import com.ofni.service.ai.ComfyUiPrompt;
import com.ofni.service.ai.Guardrails;
import com.ofni.service.ai.GuardrailsResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import jakarta.annotation.PostConstruct;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

/**
 * Servicio de generación de imagen local-first vía ComfyUI (Qwen-Image-2.1 quantizado).
 *
 * Todo el flujo corre en la máquina del usuario: no hay APIs externas de generación de imagen.
 * Incluye guardrails para evitar alucinaciones y contenido inapropiado.
 */
@Service
public class ImageGenerationService {

    private static final Logger log = LoggerFactory.getLogger(ImageGenerationService.class);

    private final ComfyUiClient comfyUi;
    private final UploadProperties uploadProperties;
    private final Guardrails guardrails;

    @Value("${app.ai.image.enabled:true}")
    private boolean enabled;

    @Value("${app.ai.image.base-url:http://comfyui:8188}")
    private String comfyUiBaseUrl;

    @Value("${app.ai.image.model:unsloth/Qwen-Image-2.1-GGUF}")
    private String imageModel;

    @Value("${app.ai.image.quantization:Q4_K_M}")
    private String quantization;

    @Value("${app.ai.image.width:1024}")
    private int defaultWidth;

    @Value("${app.ai.image.height:1024}")
    private int defaultHeight;

    @Value("${app.ai.image.steps:20}")
    private int defaultSteps;

    @Value("${app.ai.image.guidance:3.5}")
    private double defaultGuidance;

    @Value("${app.ai.image.try-on-enabled:true}")
    private boolean tryOnEnabled;

    private Path outputDir;

    public ImageGenerationService(ComfyUiClient comfyUi,
                                  UploadProperties uploadProperties,
                                  Guardrails guardrails) {
        this.comfyUi = comfyUi;
        this.uploadProperties = uploadProperties;
        this.guardrails = guardrails;
    }

    @PostConstruct
    void init() {
        this.outputDir = Path.of(uploadProperties.getDirectory(), "generated");
        try {
            Files.createDirectories(outputDir);
        } catch (Exception e) {
            log.warn("No se pudo crear directorio de imágenes generadas: {}", e.getMessage());
        }
    }

    /**
     * Genera una imagen de outfit basada en el prompt del outfit recomendado.
     * Devuelve la ruta relativa de la imagen generada.
     */
    public String generateOutfitImage(OutfitResponse outfit, String styleReference) {
        if (!enabled) {
            throw new ResponseStatusException(
                org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                "Generación de imagen desactivada. Configura app.ai.image.enabled=true");
        }

        var prompt = buildOutfitPrompt(outfit, styleReference);

        GuardrailsResult validation = guardrails.validateImagePrompt(prompt);
        if (!validation.valid()) {
            throw new ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST,
                "Prompt rechazado por guardrails: " + validation.reason());
        }

        try {
            var workflow = loadWorkflow("text-to-image-qwen.json");
            var filled = fillPrompt(workflow, prompt);

            String promptId = comfyUi.queuePrompt(filled).join();
            promptId = comfyUi.waitForCompletion(promptId);
            byte[] imageBytes = comfyUi.getOutputImage(promptId);

            var imagePath = saveGeneratedImage(imageBytes, outfit);
            log.info("Imagen de outfit generada: {}", imagePath);
            return imagePath;
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error generando imagen de outfit: {}", e.getMessage(), e);
            throw new ResponseStatusException(
                org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                "Error generando imagen de outfit: " + e.getMessage());
        }
    }

    /**
     * Virtual Try-On: genera una imagen de la persona usando el outfit recomendado.
     */
    public String tryOnOutfit(String inputImagePath, OutfitResponse outfit) {
        if (!tryOnEnabled) {
            throw new ResponseStatusException(
                org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                "Try-on desactivado. Configura app.ai.image.try-on-enabled=true");
        }

        var personImage = Path.of(inputImagePath);
        if (!Files.exists(personImage)) {
            throw new ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND,
                "Imagen de persona no encontrada: " + inputImagePath);
        }

        var prompt = buildTryOnPrompt(outfit);

        GuardrailsResult validation = guardrails.validateImagePrompt(prompt);
        if (!validation.valid()) {
            throw new ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST,
                "Prompt de try-on rechazado por guardrails: " + validation.reason());
        }

        try {
            var workflow = loadWorkflow("try-on-qwen.json");
            var filled = fillTryOnWorkflow(workflow, personImage.toString(), prompt);

            String promptId = comfyUi.queuePrompt(filled).join();
            promptId = comfyUi.waitForCompletion(promptId);
            byte[] imageBytes = comfyUi.getOutputImage(promptId);

            var imagePath = saveGeneratedImage(imageBytes, outfit);
            log.info("Try-on generado: {}", imagePath);
            return imagePath;
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error en try-on: {}", e.getMessage(), e);
            throw new ResponseStatusException(
                org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                "Error generando try-on: " + e.getMessage());
        }
    }

    public boolean isAvailable() {
        return enabled && comfyUi.isReachable();
    }

    /* ── helpers privados ──────────────────────────────────────────── */

    private String buildOutfitPrompt(OutfitResponse outfit, String styleReference) {
        var items = new StringBuilder();
        for (var item : outfit.items()) {
            items.append("- ")
                .append(item.name())
                .append(" (").append(item.category()).append(", ")
                .append(item.slot()).append(") ")
                .append("color: ").append(item.colorPalette() != null && !item.colorPalette().isEmpty()
                    ? item.colorPalette().get(0) : "neutro")
                .append(", material: ").append(item.material() != null ? item.material() : "tela")
                .append(";\n");
        }

        return """
            Fotografía de estudio de un outfit completo, iluminación profesional, fondo neutro, 8k, texturas realistas.

            OCASIÓN: %s
            TEMPERATURA: %.1f°C a %.1f°C

            PRENDAS:
            %s

            ESTILO: %s, paleta cromática armoniosa, capas coherentes, apropiado para la temporada.
            No incluir texto, marcas de agua, logotipos ni personas. Solo la ropa sobre maniquí invisible o fondo neutro.
            """.formatted(
            outfit.occasion(),
            outfit.minTemperature() != null ? outfit.minTemperature() : 20.0,
            outfit.maxTemperature() != null ? outfit.maxTemperature() : 25.0,
            items,
            styleReference != null ? styleReference : "casual, limpio, minimalista"
        );
    }

    private String buildTryOnPrompt(OutfitResponse outfit) {
        var items = new StringBuilder();
        for (var item : outfit.items()) {
            items.append("- ")
                .append(item.name())
                .append(" ").append(item.category())
                .append(" color ").append(item.colorPalette() != null && !item.colorPalette().isEmpty()
                    ? item.colorPalette().get(0) : "neutro")
                .append("; ");
        }

        return """
            La persona de la foto usando las siguientes prendas: %s
            Ajustar la ropa al cuerpo de la persona, mantener el rostro y la pose originales.
            Iluminación natural, fotografía realista, sin distorsionar la anatomía.
            """.formatted(items);
    }

    private String loadWorkflow(String name) {
        var workflowPath = Path.of("comfyui", "workflows", name);
        try {
            return new String(Files.readAllBytes(workflowPath));
        } catch (Exception e) {
            throw new ResponseStatusException(
                org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                "Workflow no encontrado: " + name);
        }
    }

    private String fillPrompt(String workflowJson, String prompt) {
        return workflowJson.replace("PROMPT_PLACEHOLDER", prompt)
            .replace("SEED_PLACEHOLDER", String.valueOf((int) (Math.random() * 1_000_000)));
    }

    private String fillTryOnWorkflow(String workflowJson, String personImage, String prompt) {
        return workflowJson
            .replace("PERSON_IMAGE_PLACEHOLDER", personImage)
            .replace("OUTFIT_PROMPT_PLACEHOLDER", prompt)
            .replace("SEED_PLACEHOLDER", String.valueOf((int) (Math.random() * 1_000_000)));
    }

    private String saveGeneratedImage(byte[] imageBytes, OutfitResponse outfit) {
        var fileName = "ofni_" + outfit.id() + "_" + Instant.now().toEpochMilli() + ".png";
        var targetPath = outputDir.resolve(fileName);
        try {
            Files.write(targetPath, imageBytes);
            return "/uploads/generated/" + fileName;
        } catch (Exception e) {
            throw new ResponseStatusException(
                org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                "No se pudo guardar la imagen generada: " + e.getMessage());
        }
    }

    public AiModelInfo getImageModelInfo() {
        return new AiModelInfo(
            "qwen-image-2-1-quantized",
            ModelType.IMAGE_GENERATION,
            "Qwen-Image-2.1 (Q4_K_M quantized)",
            "Generación de imagen local para outfits y try-on virtual",
            4600L,
            isAvailable(),
            "local",
            comfyUiBaseUrl
        );
    }
}
