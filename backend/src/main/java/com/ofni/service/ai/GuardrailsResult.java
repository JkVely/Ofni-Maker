package com.ofni.service.ai;

public record GuardrailsResult(
    boolean valid,
    String reason
) {}
