package com.luis_jsx.bistro_360.config;

import java.io.IOException;
import java.util.List;

import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.CorsProcessor;
import org.springframework.web.cors.DefaultCorsProcessor;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Whitelist CORS única para toda la API (Fase 7, design §2). El filtro
 * CORS corre antes de la cadena de seguridad: el preflight se resuelve sin
 * autenticación ni límites del limitador.
 *
 * Para requests reales con origen no listado NO se rechaza la petición: se
 * omiten las cabeceras CORS y el resto del procesamiento es idéntico (el
 * bloqueo de lectura lo aplica el navegador, sin exponer comportamiento
 * distinto a clientes no-navegador que envían `Origin`).
 */
@Configuration
public class CorsConfig {

	@Bean
	CorsConfigurationSource corsConfigurationSource(CorsProperties properties) {
		CorsConfiguration configuration = new CorsConfiguration();
		// Lista vacía ⇒ ningún origen autorizado ⇒ cero cabeceras CORS.
		configuration.setAllowedOrigins(properties.allowedOrigins());
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key"));
		configuration.setMaxAge(properties.maxAge());
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/v1/**", configuration);
		return source;
	}

	@Bean
	FilterRegistrationBean<CorsFilter> corsFilterRegistration(CorsConfigurationSource corsConfigurationSource) {
		CorsFilter filter = new CorsFilter(corsConfigurationSource);
		filter.setCorsProcessor(new HeaderlessCorsProcessor());
		FilterRegistrationBean<CorsFilter> registration = new FilterRegistrationBean<>(filter);
		// Tras el rate limiter (-10) y antes de la cadena de seguridad.
		registration.setOrder(SecurityFilterProperties.DEFAULT_FILTER_ORDER - 5);
		registration.addUrlPatterns("/api/v1/*");
		return registration;
	}

	/**
	 * Preflight: rechazo 403 del default (origen o cabecera no autorizada).
	 * Request real con origen no listado: sin cabeceras CORS y la petición
	 * sigue su curso normal.
	 */
	static final class HeaderlessCorsProcessor implements CorsProcessor {

		private final DefaultCorsProcessor delegate = new DefaultCorsProcessor();

		@Override
		public boolean processRequest(CorsConfiguration config, HttpServletRequest request,
				HttpServletResponse response) throws IOException {
			boolean preflight = "OPTIONS".equalsIgnoreCase(request.getMethod())
					&& request.getHeader(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD) != null;
			if (preflight) {
				return delegate.processRequest(config, request, response);
			}
			if (config == null) {
				return true;
			}
			String origin = request.getHeader(HttpHeaders.ORIGIN);
			if (origin == null || config.checkOrigin(origin) == null) {
				return true;
			}
			return delegate.processRequest(config, request, response);
		}
	}
}
