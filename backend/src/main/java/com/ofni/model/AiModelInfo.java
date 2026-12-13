package com.ofni.model;

/**
 * Información de un modelo IA disponible en el sistema.
 * Expone al frontend qué modelos hay, cuál está activo y cómo instalar otros.
 */
public record AiModelInfo(
    String id,
    ModelType type,
    String name,
    String description,
    Long sizeMb,
    boolean installed,
    String source, // "local" | "ollama"
    String pathOrUrl
) {}