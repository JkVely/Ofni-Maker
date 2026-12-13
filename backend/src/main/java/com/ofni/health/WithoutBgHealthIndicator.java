package com.ofni.health;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class WithoutBgHealthIndicator implements HealthIndicator {

    private final com.ofni.service.BackgroundRemovalService backgroundRemovalService;

    public WithoutBgHealthIndicator(com.ofni.service.BackgroundRemovalService backgroundRemovalService) {
        this.backgroundRemovalService = backgroundRemovalService;
    }

    @Override
    public Health health() {
        if (backgroundRemovalService != null) {
            return Health.up()
                .withDetail("service", "withoutbg")
                .build();
        }
        return Health.down()
            .withDetail("service", "withoutbg")
            .withDetail("error", "service not initialized")
            .build();
    }
}
