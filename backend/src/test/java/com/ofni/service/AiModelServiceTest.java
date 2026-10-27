package com.ofni.service;

import com.ofni.model.AiModelInfo;
import com.ofni.model.ModelType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitarios de AiModelService (registro, listado, default).
 */
@DisplayName("AiModelService")
class AiModelServiceTest {

    private AiModelService newService(String defaultModel, String available) {
        return new AiModelService() {
            @Override
            public String getDefaultModelId() { return defaultModel; }
        };
    }

    @Test
    @DisplayName("Lista modelos registrados (4 modelos: onnx, ollama-vision, ollama-fast, yolov8n-cls-quantized)")
    void listModels() {
        var service = new AiModelService();
        var models = service.listModels();
        assertEquals(4, models.size());
        assertTrue(models.stream().anyMatch(m -> m.id().equals("onnx")));
        assertTrue(models.stream().anyMatch(m -> m.id().equals("ollama-vision")));
        assertTrue(models.stream().anyMatch(m -> m.id().equals("ollama-fast")));
        assertTrue(models.stream().anyMatch(m -> m.id().equals("yolov8n-cls-quantized")));
    }

    @Test
    @DisplayName("Modelo por defecto es onnx")
    void defaultModel() {
        var service = new AiModelService();
        var model = service.getDefaultModel();
        assertNotNull(model);
        assertEquals("onnx", model.id());
        assertEquals(ModelType.ONNX_CLASSIFIER, model.type());
    }

    @Test
    @DisplayName("getModel devuelve null para ID inexistente")
    void unknownModelReturnsNull() {
        var service = new AiModelService();
        assertNull(service.getModel("no-existe"));
    }

    @Test
    @DisplayName("isInstalled devuelve true para onnx y false para yolov8n quantizado")
    void installedStatus() {
        var service = new AiModelService();
        assertTrue(service.isInstalled("onnx"));
        assertTrue(service.isInstalled("ollama-vision"));
        assertFalse(service.isInstalled("yolov8n-cls-quantized"));
    }

    @Test
    @DisplayName("Config contiene defaultModel y availableModels")
    void configStructure() {
        var service = new AiModelService();
        var config = service.getConfig();
        assertEquals("onnx", config.get("defaultModel"));
        var available = (List<String>) config.get("availableModels");
        assertTrue(available.contains("onnx"));
        assertTrue(available.contains("ollama-vision"));
        assertTrue(available.contains("ollama-fast"));
        assertTrue(available.contains("yolov8n-cls-quantized"));
    }

    @Test
    @DisplayName("AiModelInfo tiene campos requeridos no nulos")
    void modelInfoFields() {
        var service = new AiModelService();
        var model = service.getModel("onnx");
        assertNotNull(model.id());
        assertNotNull(model.type());
        assertNotNull(model.name());
        assertNotNull(model.description());
        assertNotNull(model.sizeMb());
        assertNotNull(model.source());
        assertNotNull(model.pathOrUrl());
    }
}
