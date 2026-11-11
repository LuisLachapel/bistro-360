package com.luis_jsx.bistro_360.common.ratelimit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.auth.AbstractAuthApiTest;

/**
 * Fase 7, task 1.3: con `app.rate-limit.login.enabled=false` el endpoint
 * restaura su comportamiento sin limitador (ningún `429`).
 *
 * Clase propia (no anidada) porque el override cambia la configuración del
 * contexto y Spring lo aísla del resto de la suite.
 */
@AutoConfigureMockMvc
class RateLimitDisabledApiTest extends AbstractAuthApiTest {

	@Autowired
	RateLimiter rateLimiter;

	@Autowired
	MockMvc mockMvc;

	@DynamicPropertySource
	static void rateLimits(DynamicPropertyRegistry registry) {
		registry.add("app.rate-limit.login.enabled", () -> false);
		registry.add("app.rate-limit.login.limit", () -> 2);
	}

	@BeforeEach
	void resetLimiter() {
		rateLimiter.reset();
	}

	@org.junit.jupiter.api.Test
	void disabledLimitRestoresEndpointBehavior() throws Exception {
		String body = """
				{"email":"%s","password":"%s"}
				""".formatted(ADMIN_EMAIL, ADMIN_PASSWORD);
		for (int i = 0; i < 6; i++) {
			mockMvc.perform(post("/api/v1/auth/login").contentType(JSON).content(body))
					.andExpect(status().isOk());
		}
	}
}
