package com.ofni.service.ai;

public record ComfyUiImage(
    String filename,
    String subfolder,
    String type,
    byte[] data
) {}
