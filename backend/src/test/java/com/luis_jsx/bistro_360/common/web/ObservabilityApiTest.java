package com.luis_jsx.bistro_360.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.luis_jsx.bistro_360.auth.AbstractAuthApiTest;

/**
 * Fase 7, tasks 5.1–5.4: `/actuator/health` anónimo `200` sin detalles;
 * `/actuator/metrics` anónimo `401`, MANAGER `403`, ADMIN `200`; el MDC
 * `requestId` (RequestContextFilter) se propaga a la respuesta vía la
 * cabecera `X-Request-Id` (echo del entrante o UUID generado).
 */
class ObservabilityApiTest extends AbstractAuthApiTest {

	@DynamicPropertySource
	static void docs(DynamicPropertyRegistry registry) {
		registry.add("app.docs.enabled", () -> "true");
	}

	@Test
	void healthIsPublicWithoutDetails() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"))
				.andExpect(jsonPath("$.details").doesNotExist())
				.andExpect(jsonPath("$.components").doesNotExist());
	}

	@Test
	void metricsRequireAdmin() throws Exception {
		// Anónimo: 401.
		mockMvc.perform(get("/actuator/metrics"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

		// MANAGER: 403.
		createUser("manager@bistro360.local", "Manager12345", "Manager", "MANAGER");
		String managerToken = login("manager@bistro360.local", "Manager12345");
		mockMvc.perform(get("/actuator/metrics").header("Authorization", "Bearer " + managerToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		// ADMIN: 200 con nombres de métricas.
		String adminToken = login(ADMIN_EMAIL, ADMIN_PASSWORD);
		mockMvc.perform(get("/actuator/metrics").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.names").isNotEmpty());
	}

	@Test
	void incomingRequestIdIsEchoedAndUsedForMdc() throws Exception {
		mockMvc.perform(get("/actuator/health").header(RequestContextFilter.REQUEST_ID_HEADER, "trace-abc-42"))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse()
						.getHeader(RequestContextFilter.REQUEST_ID_HEADER)).isEqualTo("trace-abc-42"));
	}

	@Test
	void missingRequestIdIsGeneratedAsUuid() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse()
						.getHeader(RequestContextFilter.REQUEST_ID_HEADER))
						.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"));
	}

	@Test
	void hostileRequestIdIsReplacedByGeneratedUuid() throws Exception {
		// Carácter no imprimible-ASCII dentro del tramo conservado: se
		// descarta entero y se genera UUID.
		String hostile = "é" + "x".repeat(70);
		mockMvc.perform(get("/actuator/health").header(RequestContextFilter.REQUEST_ID_HEADER, hostile))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse()
						.getHeader(RequestContextFilter.REQUEST_ID_HEADER))
						.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"));
	}
}
