package com.luis_jsx.bistro_360.config;

import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.luis_jsx.bistro_360.common.web.RequestContextFilter;

/**
 * Registro del filtro de contexto de request (Fase 7). Corre tras la cadena
 * de seguridad (order > security) para poder leer al actor autenticado en el
 * cierre de la request; el MDC `requestId` queda disponible para todos los
 * logs de la aplicación y se limpia al terminar.
 */
@Configuration
public class ObservabilityConfig {

	@Bean
	FilterRegistrationBean<RequestContextFilter> requestContextFilterRegistration() {
		FilterRegistrationBean<RequestContextFilter> registration = new FilterRegistrationBean<>(
				new RequestContextFilter());
		// Después de la cadena de seguridad, antes del DispatcherServlet.
		registration.setOrder(SecurityFilterProperties.DEFAULT_FILTER_ORDER + 10);
		return registration;
	}
}
