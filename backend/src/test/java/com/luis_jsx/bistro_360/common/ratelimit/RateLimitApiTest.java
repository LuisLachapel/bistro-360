package com.luis_jsx.bistro_360.common.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.luis_jsx.bistro_360.auth.AbstractAuthApiTest;

/**
 * Fase 7, task 1.3: `429 RATE_LIMITED` + `Retry-After`, claves y exclusiones
 * del limitador. Umbrales reducidos vía propiedades dinámicas (crean un
 * contexto propio; el resto de la suite corre con los límites generosos de
 * `application-test.properties`).
 */
class RateLimitApiTest extends AbstractAuthApiTest {

	private static final String ADMIN_BODY = """
			{"email":"%s","password":"%s"}
			""".formatted(ADMIN_EMAIL, ADMIN_PASSWORD);

	@Autowired
	RateLimiter rateLimiter;

	@DynamicPropertySource
	static void rateLimits(DynamicPropertyRegistry registry) {
		registry.add("app.rate-limit.login.limit", () -> 3);
		registry.add("app.rate-limit.create-reservation.limit", () -> 2);
		registry.add("app.rate-limit.lookup.limit", () -> 4);
	}

	@BeforeEach
	void resetLimiter() {
		rateLimiter.reset();
	}

	@Test
	void loginExcessGets429WithRateLimitedAndRetryAfter() throws Exception {
		for (int i = 0; i < 3; i++) {
			mockMvc.perform(post("/api/v1/auth/login").contentType(JSON).content(ADMIN_BODY))
					.andExpect(status().isOk());
		}
		mockMvc.perform(post("/api/v1/auth/login").contentType(JSON).content(ADMIN_BODY))
				.andExpect(status().isTooManyRequests())
				.andExpect(header().string("Retry-After", org.hamcrest.Matchers.matchesPattern("[1-9][0-9]*")))
				.andExpect(jsonPath("$.code").value("RATE_LIMITED"));
	}

	@Test
	void loginKeyIsIpPlusEmail() throws Exception {
		for (int i = 0; i < 3; i++) {
			mockMvc.perform(post("/api/v1/auth/login").contentType(JSON).content(ADMIN_BODY))
					.andExpect(status().isOk());
		}
		// La misma IP agotó el límite del admin; otro email sigue en su propia clave.
		createUser("host@bistro360.local", "Host12345", "Host", "HOST");
		mockMvc.perform(post("/api/v1/auth/login").contentType(JSON)
				.content("""
						{"email":"host@bistro360.local","password":"Host12345"}
						"""))
				.andExpect(status().isOk());
	}

	@Test
	void lookupDoesNotInheritLoginCounter() throws Exception {
		for (int i = 0; i < 3; i++) {
			mockMvc.perform(post("/api/v1/auth/login").contentType(JSON).content(ADMIN_BODY))
					.andExpect(status().isOk());
		}
		mockMvc.perform(post("/api/v1/reservations/lookup").contentType(JSON)
				.content("""
						{"code":"ABC123","email":"guest@example.com"}
						"""))
				.andExpect(result -> assertThat(result.getResponse().getStatus())
						.as("lookup no hereda el límite de login").isNotEqualTo(429));
	}

	@Test
	void adminEndpointsAreNeverLimited() throws Exception {
		MvcResult first = mockMvc.perform(post("/api/v1/auth/login").contentType(JSON).content(ADMIN_BODY))
				.andExpect(status().isOk())
				.andReturn();
		String adminToken = JsonPath.read(first.getResponse().getContentAsString(), "$.accessToken");
		for (int i = 0; i < 5; i++) {
			// Agota el límite de login por la clave IP+email del admin.
			mockMvc.perform(post("/api/v1/auth/login").contentType(JSON).content(ADMIN_BODY))
					.andExpect(result -> assertThat(result.getResponse().getStatus())
							.isIn(200, 429));
		}
		mockMvc.perform(get("/api/v1/admin/users?page=0&size=1")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk());
	}

	@Test
	void preflightOptionsAreNeverLimited() throws Exception {
		for (int i = 0; i < 5; i++) {
			mockMvc.perform(post("/api/v1/auth/login").contentType(JSON).content(ADMIN_BODY))
					.andExpect(result -> assertThat(result.getResponse().getStatus()).isIn(200, 429));
		}
		mockMvc.perform(options("/api/v1/reservations"))
				.andExpect(result -> assertThat(result.getResponse().getStatus())
						.as("preflight nunca recibe 429").isNotEqualTo(429));
	}

	@Test
	void createReservationHasItsOwnIpCounter() throws Exception {
		// Cuerpo inválido a propósito: el filtro cuenta antes de validar el DTO.
		String invalidBody = "{}";
		for (int i = 0; i < 2; i++) {
			mockMvc.perform(post("/api/v1/reservations").contentType(JSON).content(invalidBody))
					.andExpect(status().isBadRequest());
		}
		mockMvc.perform(post("/api/v1/reservations").contentType(JSON).content(invalidBody))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.code").value("RATE_LIMITED"));
	}
}
