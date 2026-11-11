package com.luis_jsx.bistro_360.common.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.luis_jsx.bistro_360.auth.AbstractAuthApiTest;

/**
 * Fase 7, task 4.2: documentación re-activada en prod con
 * `app.docs.enabled=admin` — ADMIN `200`, anónimo `401`, MANAGER `403`.
 * El smoke de dev/test (anónimo `200`) vive en `OpenApiSmokeTest`.
 */
class ApiDocsProdAdminTest extends AbstractAuthApiTest {

	@DynamicPropertySource
	static void adminDocs(DynamicPropertyRegistry registry) {
		registry.add("app.docs.enabled", () -> "admin");
	}

	@Test
	void docsRequireAdminWhenEnabledInProd() throws Exception {
		String adminToken = login(ADMIN_EMAIL, ADMIN_PASSWORD);

		// Anónimo: 401.
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
		mockMvc.perform(get("/swagger-ui.html")).andExpect(status().isUnauthorized());

		// ADMIN: 200.
		mockMvc.perform(get("/v3/api-docs").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk());

		// MANAGER: 403.
		createUser("manager@bistro360.local", "Manager12345", "Manager", "MANAGER");
		String managerToken = login("manager@bistro360.local", "Manager12345");
		mockMvc.perform(get("/v3/api-docs").header("Authorization", "Bearer " + managerToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}
}
