package com.ofni.controller;

import com.ofni.model.AiModelInfo;
import com.ofni.model.ModelType;
import com.ofni.service.AiModelService;
import com.ofni.service.ImageGenerationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiModelService aiModelService;
    private final ImageGenerationService imageGenerationService;

    public AiController(AiModelService aiModelService,
                        ImageGenerationService imageGenerationService) {
        this.aiModelService = aiModelService;
        this.imageGenerationService = imageGenerationService;
    }

    /**
     * Lista todos los modelos IA disponibles con su estado (instalado/no instalado).
     */
    @GetMapping("/models")
    public ResponseEntity<List<AiModelInfo>> listModels() {
        return ResponseEntity.ok(aiModelService.listModels());
    }

    /**
     * Devuelve el modelo actualmente configurado como por defecto.
     */
    @GetMapping("/models/default")
    public ResponseEntity<AiModelInfo> getDefaultModel() {
        var model = aiModelService.getDefaultModel();
        if (model == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(model);
    }

    /**
     * Devuelve la configuración completa de IA (default, disponibles, modelos).
     */
    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getConfig() {
        return ResponseEntity.ok(aiModelService.getConfig());
    }

    /**
     * Indica si la generación de imágenes de outfit está disponible.
     */
    @GetMapping("/image-generation/status")
    public ResponseEntity<Map<String, Object>> imageGenerationStatus() {
        var status = new java.util.HashMap<String, Object>();
        status.put("available", imageGenerationService.isAvailable());
        status.put("endpoint", imageGenerationService.getGenerationEndpoint());
        status.put("note", "Generación de imágenes vía ComfyUI / Stable Diffusion no configurada. "
            + "Ver Wiki para habilitar.");
        return ResponseEntity.ok(status);
    }

    /**
     * Tipos de modelo soportados (para que el frontend sepa qué esperar).
     */
    @GetMapping("/types")
    public ResponseEntity<List<ModelType>> listTypes() {
        return ResponseEntity.ok(List.of(ModelType.values()));
    }
}
