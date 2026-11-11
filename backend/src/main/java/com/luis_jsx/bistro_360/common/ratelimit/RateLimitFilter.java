package com.luis_jsx.bistro_360.common.ratelimit;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import com.luis_jsx.bistro_360.common.error.SecurityProblemWriter;
import com.luis_jsx.bistro_360.config.RateLimitProperties;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/**
 * Límite de tasa de los tres endpoints públicos (Fase 7, design §1). Corre
 * antes de la cadena de seguridad, así que escribe la respuesta con
 * `SecurityProblemWriter` (fuera del MVC) e incluye `Retry-After`. Preflight
 * `OPTIONS` y cualquier otra ruta (incluida `/api/v1/admin/**`) quedan fuera.
 */
public class RateLimitFilter extends OncePerRequestFilter {

	private static final String LOGIN_PATH = "/api/v1/auth/login";
	private static final String RESERVATIONS_PATH = "/api/v1/reservations";
	private static final String LOOKUP_PATH = "/api/v1/reservations/lookup";
	private static final String ADMIN_PREFIX = "/api/v1/admin/";

	private final SecurityProblemWriter problemWriter;
	private final RateLimiter rateLimiter;
	private final RateLimitProperties properties;
	private final JsonMapper jsonMapper;

	public RateLimitFilter(SecurityProblemWriter problemWriter, RateLimiter rateLimiter,
			RateLimitProperties properties, JsonMapper jsonMapper) {
		this.problemWriter = problemWriter;
		this.rateLimiter = rateLimiter;
		this.properties = properties;
		this.jsonMapper = jsonMapper;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || request.getRequestURI().startsWith(ADMIN_PREFIX)) {
			chain.doFilter(request, response);
			return;
		}

		RateLimitProperties.EndpointRule loginRule = properties.login();
		RateLimitProperties.EndpointRule createRule = properties.createReservation();
		RateLimitProperties.EndpointRule lookupRule = properties.lookup();
		String uri = request.getRequestURI();
		boolean isPost = "POST".equalsIgnoreCase(request.getMethod());

		if (isPost && LOGIN_PATH.equals(uri) && loginRule.active()) {
			var wrapped = new CachedBodyRequestWrapper(request);
			if (checkLimit(request, response, "login:" + clientIp(request) + ":" + loginEmail(wrapped), loginRule)) {
				return;
			}
			chain.doFilter(wrapped, response);
			return;
		}
		if (isPost && LOOKUP_PATH.equals(uri) && lookupRule.active()) {
			if (checkLimit(request, response, "lookup:" + clientIp(request), lookupRule)) {
				return;
			}
			chain.doFilter(request, response);
			return;
		}
		if (isPost && RESERVATIONS_PATH.equals(uri) && createRule.active()) {
			if (checkLimit(request, response, "createReservation:" + clientIp(request), createRule)) {
				return;
			}
		}
		// Todos los demás métodos/rutas (incluido el resto de la API) pasan sin contar.
		chain.doFilter(request, response);
	}

	/** @return true cuando la petición fue rechazada (respuesta ya escrita). */
	private boolean checkLimit(HttpServletRequest request, HttpServletResponse response, String key,
			RateLimitProperties.EndpointRule rule) throws IOException {
		long retryAfterSeconds = rateLimiter.checkAndCount(key, rule.limitOrDefault(), rule.window());
		if (retryAfterSeconds > 0) {
			response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
			problemWriter.write(request, response, HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
					"Too many requests");
			return true;
		}
		return false;
	}

	private String clientIp(HttpServletRequest request) {
		String remote = request.getRemoteAddr();
		return remote == null ? "unknown" : remote;
	}

	/** Email del cuerpo del login para la clave (tolerante a JSON inválido). */
	private String loginEmail(CachedBodyRequestWrapper request) {
		try {
			var payload = jsonMapper.readValue(request.getBody(), java.util.Map.class);
			Object email = payload == null ? null : payload.get("email");
			return email == null ? "" : email.toString().trim().toLowerCase();
		} catch (Exception ex) {
			// Un cuerpo inválido se contabiliza por IP; el 400 lo resuelve el DTO.
			return "";
		}
	}
}
