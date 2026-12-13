package com.ofni.service.ai;

public record ImageGenerationResult(
    String promptId,
    String imageUrl,
    String model,
    long latencyMs,
    boolean nsfwDetected
) {}
