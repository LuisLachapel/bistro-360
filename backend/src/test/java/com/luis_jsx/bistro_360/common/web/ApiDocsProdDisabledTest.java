package com.luis_jsx.bistro_360.common.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.luis_jsx.bistro_360.AbstractIntegrationTest;

/**
 * Fase 7, task 4.2: perfil prod simulado — `springdoc` desactivado y
 * `app.docs.enabled=false`. La documentación desaparece (`404`) sin afectar
 * ni un byte a `/api/v1/**`.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiDocsProdDisabledTest extends AbstractIntegrationTest {

	@Autowired
	MockMvc mockMvc;

	@DynamicPropertySource
	static void prodDocs(DynamicPropertyRegistry registry) {
		registry.add("springdoc.api-docs.enabled", () -> false);
		registry.add("springdoc.swagger-ui.enabled", () -> false);
		registry.add("app.docs.enabled", () -> false);
	}

	@Test
	void apiDocsAreNotFoundInProd() throws Exception {
		mockMvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
		mockMvc.perform(get("/v3/api-docs/default")).andExpect(status().isNotFound());
		mockMvc.perform(get("/swagger-ui.html")).andExpect(status().isNotFound());
		mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isNotFound());
	}

	@Test
	void apiEndpointsAreUnaffected() throws Exception {
		mockMvc.perform(get("/api/v1/menu/dishes")).andExpect(status().isOk());
	}
}
