package com.luis_jsx.bistro_360.config;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Whitelist CORS por entorno (Fase 7, design §2). Orígenes desde
 * `CORS_ALLOWED_ORIGINS` (split por coma); con la lista vacía el
 * `CorsConfigurationSource` no autoriza ningún origen: cero cabeceras
 * `Access-Control-*` (la API queda same-origin). Sin comodín `*`.
 */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins, Duration maxAge) {

	public CorsProperties {
		allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
		if (maxAge == null || maxAge.isZero() || maxAge.isNegative()) {
			maxAge = Duration.ofHours(1);
		}
	}
}
