package com.luis_jsx.bistro_360.common.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import com.luis_jsx.bistro_360.AbstractIntegrationTest;

/**
 * Fase 7, task 2.2: con `app.cors.allowed-origins` vacío (default) la API
 * queda same-origin: sin cabeceras CORS y preflight rechazado.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CorsDisabledApiTest extends AbstractIntegrationTest {

	private static final String ANY_ORIGIN = "http://localhost:5173";

	@Autowired
	MockMvc mockMvc;

	@Test
	void withoutConfiguredOriginsNoCorsHeadersAreEmitted() throws Exception {
		mockMvc.perform(get("/api/v1/menu/categories").header(HttpHeaders.ORIGIN, ANY_ORIGIN))
				.andExpect(status().isOk())
				.andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
	}

	@Test
	void preflightWithoutConfiguredOriginsIsRejected() throws Exception {
		mockMvc.perform(options("/api/v1/reservations")
						.header(HttpHeaders.ORIGIN, ANY_ORIGIN)
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
				.andExpect(status().isForbidden())
				.andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
	}
}
