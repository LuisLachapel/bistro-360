package com.luis_jsx.bistro_360.common.ratelimit;

import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.luis_jsx.bistro_360.common.error.SecurityProblemWriter;
import com.luis_jsx.bistro_360.config.RateLimitProperties;

import tools.jackson.databind.json.JsonMapper;

/**
 * Registro del filtro de rate limit (Fase 7). Orden previo a la cadena de
 * seguridad para poder cortar antes de deserialize tokens (el intento de login
 * ni siquiera toca el filter chain de Spring Security).
 */
@Configuration
public class RateLimitConfig {

	@Bean
	RateLimiter rateLimiter() {
		return new RateLimiter();
	}

	@Bean
	FilterRegistrationBean<RateLimitFilter> rateLimitFilter(SecurityProblemWriter problemWriter,
			RateLimiter rateLimiter, RateLimitProperties properties, JsonMapper jsonMapper) {
		FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>(
				new RateLimitFilter(problemWriter, rateLimiter, properties, jsonMapper));
		registration.setOrder(SecurityFilterProperties.DEFAULT_FILTER_ORDER - 10);
		registration.addUrlPatterns("/api/v1/*");
		return registration;
	}
}
