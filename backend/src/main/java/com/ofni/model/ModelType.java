package com.ofni.model;

/**
 * Tipo de modelo IA y su propósito en el pipeline de OFNI.
 */
public enum ModelType {
    ONNX_CLASSIFIER,   // Clasificación rápida local (tipo, slot, bounding box)
    OLLAMA_VISION,     // Visión por IA (material, categoría precisa, texturas)
    OLLAMA_TEXT,       // Texto rápido (generación de outfits, recomendaciones)
    IMAGE_GENERATION   // Generación de imágenes de outfit (Stable Diffusion / ComfyUI)
}