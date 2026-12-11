package com.ofni.service;

import com.ofni.model.AiModelInfo;
import com.ofni.model.ModelType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registro de modelos IA disponibles para clasificación y generación.
 * Permite configurar un modelo por defecto y exponer la lista al frontend.
 * Soporta modelos ONNX (rápido, local) y Ollama (visión, preciso).
 */
@Service
public class AiModelService {

    private final Map<String, AiModelInfo> models = new ConcurrentHashMap<>();

    @Value("${app.ai.default-model:onnx}")
    private String defaultModel = "onnx";

    @Value("${app.ai.available-models:onnx,ollama-vision,ollama-fast,yolov8n-cls-quantized}")
    private String availableModels = "onnx,ollama-vision,ollama-fast,yolov8n-cls-quantized";

    @Value("${app.onnx.model-path}")
    private String onnxModelPath;

    @Value("${app.ollama.base-url}")
    private String ollamaBaseUrl;

    @Value("${app.ollama.model:qwen2.5vl:3b}")
    private String ollamaVisionModel;

    @Value("${app.ollama.model-fast:gemma4:e4b}")
    private String ollamaFastModel;

    public AiModelService() {
        register(new AiModelInfo(
            "onnx",
            ModelType.ONNX_CLASSIFIER,
            "Fashionpedia YOLOS",
            "Clasificación rápida de prendas (tipo, slot, bounding box)",
            122L, // MB aprox
            true,
            "local",
            "../ai-models/training/fashionpedia_yolos.onnx"
        ));
        register(new AiModelInfo(
            "ollama-vision",
            ModelType.OLLAMA_VISION,
            "qwen2.5vl:3b",
            "Visión por IA: material, categoría precisa, detección de texturas",
            2463L, // MB aprox
            true,
            "ollama",
            ollamaBaseUrl
        ));
        register(new AiModelInfo(
            "ollama-fast",
            ModelType.OLLAMA_TEXT,
            "gemma4:e4b",
            "Generación de outfits y recomendaciones de texto",
            1536L, // MB aprox
            true,
            "ollama",
            ollamaBaseUrl
        ));
        register(new AiModelInfo(
            "yolov8n-cls-quantized",
            ModelType.ONNX_CLASSIFIER,
            "YOLOv8n-cls (INT8 cuantizado)",
            "Clasificación ultrarrápida (~6 MB, <5ms inferencia)",
            6L,
            false, // no instalado por defecto
            "local",
            "../ai-models/training/yolov8n-cls-quantized.onnx"
        ));
        register(new AiModelInfo(
            "qwen-image-2-1-quantized",
            ModelType.IMAGE_GENERATION,
            "Qwen-Image-2.1 (Q4_K_M quantized)",
            "Generación de imagen local para outfits y try-on virtual vía ComfyUI",
            4600L,
            false, // se instala en ComfyUI por separado
            "local",
            "http://comfyui:8188"
        ));
    }

    private void register(AiModelInfo info) {
        models.put(info.id(), info);
    }

    public List<AiModelInfo> listModels() {
        return models.values().stream().toList();
    }

    public AiModelInfo getModel(String id) {
        return models.get(id);
    }

    public AiModelInfo getDefaultModel() {
        return models.get(defaultModel);
    }

    public String getDefaultModelId() {
        return defaultModel;
    }

    public boolean isInstalled(String id) {
        AiModelInfo info = models.get(id);
        return info != null && info.installed();
    }

    public Map<String, Object> getConfig() {
        Map<String, Object> config = new ConcurrentHashMap<>();
        config.put("defaultModel", defaultModel);
        config.put("availableModels", List.of(availableModels.split(",")));
        config.put("models", listModels());
        return config;
    }
}
