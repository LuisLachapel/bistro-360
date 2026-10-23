package com.luis_jsx.bistro_360.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, Duration accessTtl, Duration refreshTtl) {

	public JwtProperties {
		if (secret == null || secret.isBlank()) {
			throw new IllegalStateException("JWT_SECRET is required and must not be blank");
		}
		if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
			throw new IllegalStateException("JWT_SECRET must contain at least 32 UTF-8 bytes");
		}
		if (accessTtl == null || accessTtl.isZero() || accessTtl.isNegative()) {
			throw new IllegalStateException("JWT_ACCESS_TTL must be a positive duration");
		}
		if (refreshTtl == null || refreshTtl.isZero() || refreshTtl.isNegative()) {
			throw new IllegalStateException("JWT_REFRESH_TTL must be a positive duration");
		}
	}
}
