package org.ikigaidigital.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("app.update")
public record UpdateProperties(int batchSize, Duration lockTimeout) {
    public UpdateProperties {
        if (batchSize < 1) {
            throw new IllegalArgumentException("app.update.batch-size must be positive");
        }
        if (lockTimeout == null || lockTimeout.isNegative() || lockTimeout.isZero()) {
            throw new IllegalArgumentException("app.update.lock-timeout must be positive");
        }
    }
}
