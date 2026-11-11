package com.luis_jsx.bistro_360.common.web;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Contexto de request por-log (Fase 7). Asigna `requestId` al MDC (respeta
 * `X-Request-Id` entrante, acotado y saneado; genera UUID si falta) y al
 * terminar escribe una línea de acceso con método, path, código, duración y
 * email autenticado si existió — nunca cabeceras `Authorization`, tokens ni
 * bodies. Se registra tras la cadena de seguridad para poder leer al actor.
 */
public class RequestContextFilter extends OncePerRequestFilter {

	static final String REQUEST_ID_HEADER = "X-Request-Id";
	static final String MDC_REQUEST_ID = "requestId";
	private static final int MAX_REQUEST_ID_LENGTH = 64;
	private static final Logger log = LoggerFactory.getLogger(RequestContextFilter.class);

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String requestId = sanitizeRequestId(request.getHeader(REQUEST_ID_HEADER));
		if (requestId == null) {
			requestId = UUID.randomUUID().toString();
		}
		MDC.put(MDC_REQUEST_ID, requestId);
		response.setHeader(REQUEST_ID_HEADER, requestId);
		long startNanos = System.nanoTime();
		try {
			chain.doFilter(request, response);
		} finally {
			log.info("REQUEST method={} path={} status={} durationMs={} requestId={} actor={}",
					request.getMethod(), request.getRequestURI(), response.getStatus(),
					(System.nanoTime() - startNanos) / 1_000_000, requestId,
					authenticatedEmail() == null ? "anonymous" : authenticatedEmail());
			MDC.remove(MDC_REQUEST_ID);
		}
	}

	/**
	 * Propaga un `X-Request-Id` confiable sólo si pertenece al cliente:
	 * imprimible ASCII y acotado; cualquier otra cosa genera UUID nuevo.
	 */
	private static String sanitizeRequestId(String incoming) {
		if (incoming == null || incoming.isBlank()) {
			return null;
		}
		String candidate = incoming.length() <= MAX_REQUEST_ID_LENGTH ? incoming : incoming.substring(0, MAX_REQUEST_ID_LENGTH);
		return candidate.chars().allMatch(c -> c >= 0x21 && c <= 0x7E) ? candidate : null;
	}

	private static String authenticatedEmail() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication instanceof JwtAuthenticationToken token
				&& token.getTokenAttributes().get("email") instanceof String email) {
			return email;
		}
		return null;
	}
}
