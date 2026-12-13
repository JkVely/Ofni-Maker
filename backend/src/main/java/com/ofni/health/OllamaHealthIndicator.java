package com.ofni.health;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class OllamaHealthIndicator implements HealthIndicator {

    private final com.ofni.service.OllamaClient ollamaClient;

    public OllamaHealthIndicator(com.ofni.service.OllamaClient ollamaClient) {
        this.ollamaClient = ollamaClient;
    }

    @Override
    public Health health() {
        if (ollamaClient != null) {
            return Health.up()
                .withDetail("service", "ollama")
                .build();
        }
        return Health.down()
            .withDetail("service", "ollama")
            .withDetail("error", "client not initialized")
            .build();
    }
}
