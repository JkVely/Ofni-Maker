package com.ofni.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class StartupValidator {

    @Value("${app.onnx.model-path}")
    private String onnxModelPath;

    @PostConstruct
    public void validate() {
        if (!Files.exists(Path.of(onnxModelPath))) {
            throw new IllegalStateException("ONNX model not found at " + onnxModelPath);
        }
    }
}
