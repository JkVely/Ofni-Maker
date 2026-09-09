package com.ofni.controller;

import com.ofni.service.BackgroundRemovalService;
import com.ofni.service.OllamaClient;
import com.ofni.service.OnnxClassificationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final OllamaClient ollama;
    private final BackgroundRemovalService bg;
    private final OnnxClassificationService onnx;
    private final String onnxModelPath;

    public HealthController(OllamaClient ollama,
                            BackgroundRemovalService bg,
                            OnnxClassificationService onnx,
                            @Value("${app.onnx.model-path}") String onnxModelPath) {
        this.ollama = ollama;
        this.bg = bg;
        this.onnx = onnx;
        this.onnxModelPath = onnxModelPath;
    }

    @GetMapping
    public Map<String, Object> health() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("timestamp", Instant.now().toString());
        status.put("service", "ofni-maker");

        Map<String, Object> components = new LinkedHashMap<>();
        components.put("ollama", Map.of("available", ollama.isAvailable()));
        components.put("rembg", Map.of("enabled", true));
        components.put("onnx_model", Map.of("exists", Files.exists(Path.of(onnxModelPath))));
        status.put("components", components);
        status.put("status", "UP");
        return status;
    }
}
