package com.luis_jsx.bistro_360.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Límites de tasa de los endpoints públicos (Fase 7). Cada endpoint tiene su
 * regla propia; los campos ausentes toman sus defaults (ventana 60s, límite
 * del endpoint) y los valores explícitos inválidos fallan en arranque
 * (fail-fast). Con `enabled=false` se restaura el comportamiento sin
 * limitador. Defaults del runbook: login 5/min por IP+email, reservas 3/min
 * por IP, lookup 20/min por IP.
 */
@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProperties(
		EndpointRule login,
		EndpointRule createReservation,
		EndpointRule lookup) {

	private static final Duration DEFAULT_WINDOW = Duration.ofSeconds(60);

	public RateLimitProperties {
		login = withDefaults(login, 5);
		createReservation = withDefaults(createReservation, 3);
		lookup = withDefaults(lookup, 20);
	}

	private static EndpointRule withDefaults(EndpointRule rule, int defaultLimit) {
		if (rule == null) {
			return new EndpointRule(null, null, null).normalized(defaultLimit);
		}
		return rule.normalized(defaultLimit);
	}

	/**
	 * Campos anidados anulables: `null` significa "no configurado" y toma el
	 * default; un valor explícito inválido falla el arranque.
	 */
	public record EndpointRule(Boolean enabled, Integer limit, Duration window) {

		public EndpointRule {
			if (limit != null && limit < 1) {
				throw new IllegalStateException("app.rate-limit limit must be a positive integer");
			}
			if (window != null && (window.isZero() || window.isNegative())) {
				throw new IllegalStateException("app.rate-limit window must be a positive duration");
			}
		}

		EndpointRule normalized(int defaultLimit) {
			return new EndpointRule(
					enabled == null ? Boolean.TRUE : enabled,
					limit == null ? defaultLimit : limit,
					window == null ? DEFAULT_WINDOW : window);
		}

		public boolean active() {
			return Boolean.TRUE.equals(enabled);
		}

		public int limitOrDefault() {
			return limit == null ? 0 : limit;
		}
	}
}
