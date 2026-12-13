package com.ofni.service.ai;

import java.util.Map;

public record ComfyUiPrompt(
    String workflow,
    Map<String, Object> clientId,
    Map<String, Object> extraData
) {}
