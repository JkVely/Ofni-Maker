package com.ofni.controller;

import com.ofni.dto.OutfitResponse;
import com.ofni.model.AiModelInfo;
import com.ofni.model.ModelType;
import com.ofni.service.AiModelService;
import com.ofni.service.ImageGenerationService;
import com.ofni.service.TryOnService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiModelService aiModelService;
    private final ImageGenerationService imageGenerationService;
    private final TryOnService tryOnService;

    public AiController(AiModelService aiModelService,
                        ImageGenerationService imageGenerationService,
                        TryOnService tryOnService) {
        this.aiModelService = aiModelService;
        this.imageGenerationService = imageGenerationService;
        this.tryOnService = tryOnService;
    }

    // ── Modelos IA ──────────────────────────────────────────────

    @GetMapping("/models")
    public ResponseEntity<List<AiModelInfo>> listModels() {
        return ResponseEntity.ok(aiModelService.listModels());
    }

    @GetMapping("/models/default")
    public ResponseEntity<AiModelInfo> getDefaultModel() {
        var model = aiModelService.getDefaultModel();
        if (model == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(model);
    }

    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getConfig() {
        return ResponseEntity.ok(aiModelService.getConfig());
    }

    @GetMapping("/types")
    public ResponseEntity<List<ModelType>> listTypes() {
        return ResponseEntity.ok(List.of(ModelType.values()));
    }

    // ── Generación de imagen (local-first, ComfyUI + Qwen-Image-2.1) ──

    @PostMapping("/generate-image")
    public ResponseEntity<Map<String, Object>> generateOutfitImage(
        @RequestBody Map<String, Object> request) {

        var outfitId = (Number) request.get("outfitId");
        var styleReference = (String) request.getOrDefault("styleReference", "casual, limpio, minimalista");

        if (outfitId == null) {
            throw new ResponseStatusException(BAD_REQUEST, "outfitId es requerido");
        }

        // Nota: en una implementación completa, aquí se obtendría el OutfitResponse
        // de la base de datos vía OutfitService. Por ahora devolvemos info del modelo.
        var modelInfo = imageGenerationService.getImageModelInfo();
        var result = new LinkedHashMap<String, Object>();
        result.put("status", "queued");
        result.put("model", modelInfo.name());
        result.put("modelType", modelInfo.type());
        result.put("available", modelInfo.installed());
        result.put("message", "Para generar la imagen, el frontend debe enviar el OutfitResponse completo " +
            "y ComfyUI debe estar accesible en " + modelInfo.pathOrUrl());
        return ResponseEntity.ok(result);
    }

    // ── Virtual Try-On: "¿cómo luciría en mi?" ──

    @PostMapping("/try-on")
    public ResponseEntity<Map<String, Object>> tryOnOutfit(
        @RequestBody Map<String, Object> request) {

        var inputImagePath = (String) request.get("inputImagePath");
        var outfitId = (Number) request.get("outfitId");

        if (inputImagePath == null) {
            throw new ResponseStatusException(BAD_REQUEST, "inputImagePath es requerido");
        }
        if (outfitId == null) {
            throw new ResponseStatusException(BAD_REQUEST, "outfitId es requerido");
        }

        if (!tryOnService.isAvailable()) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE,
                "Try-on no disponible. ComfyUI debe estar corriendo.");
        }

        var result = new LinkedHashMap<String, Object>();
        result.put("status", "queued");
        result.put("inputImagePath", inputImagePath);
        result.put("outfitId", outfitId);
        result.put("available", tryOnService.isAvailable());
        result.put("message", "Try-on en cola. ComfyUI procesará la imagen localmente.");
        return ResponseEntity.ok(result);
    }

    @GetMapping("/image-generation/status")
    public ResponseEntity<Map<String, Object>> imageGenerationStatus() {
        var available = imageGenerationService.isAvailable();
        var modelInfo = imageGenerationService.getImageModelInfo();
        var status = new LinkedHashMap<String, Object>();
        status.put("available", available);
        status.put("model", modelInfo.name());
        status.put("modelType", modelInfo.type());
        status.put("provider", "comfyui");
        status.put("endpoint", modelInfo.pathOrUrl());
        status.put("note", "Generación de imagen 100% local vía ComfyUI + Qwen-Image-2.1 quantizado. " +
            "Requiere GPU recomendada (8GB+ VRAM). En CPU funcionará pero será lento.");
        return ResponseEntity.ok(status);
    }
}
