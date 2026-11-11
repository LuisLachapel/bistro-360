package com.luis_jsx.bistro_360.common.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.luis_jsx.bistro_360.AbstractIntegrationTest;

/**
 * Fase 7, task 2.2: CORS con `app.cors.allowed-origins` configurado —
 * `Access-Control-Allow-Origin` exacto para la whitelist, sin cabeceras para
 * orígenes ajenos, preflight sin token y solo las cabeceras soportadas.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CorsApiTest extends AbstractIntegrationTest {

	private static final String ALLOWED = "http://localhost:5173";
	private static final String DISALLOWED = "http://evil.example";

	@Autowired
	MockMvc mockMvc;

	@DynamicPropertySource
	static void cors(DynamicPropertyRegistry registry) {
		registry.add("app.cors.allowed-origins", () -> ALLOWED);
	}

	@Test
	void allowedOriginGetsExactAllowOriginHeader() throws Exception {
		mockMvc.perform(get("/api/v1/menu/categories").header(HttpHeaders.ORIGIN, ALLOWED))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", ALLOWED));
	}

	@Test
	void disallowedOriginGetsNoCorsHeaders() throws Exception {
		mockMvc.perform(get("/api/v1/menu/categories").header(HttpHeaders.ORIGIN, DISALLOWED))
				.andExpect(status().isOk())
				.andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
	}

	@Test
	void preflightOfAllowedOriginIsAuthorizedWithoutToken() throws Exception {
		mockMvc.perform(options("/api/v1/reservations")
						.header(HttpHeaders.ORIGIN, ALLOWED)
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "idempotency-key, content-type"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", ALLOWED))
				.andExpect(header().string("Access-Control-Allow-Headers", containsString("idempotency-key")));
	}

	@Test
	void preflightWithUnsupportedHeaderIsNotAuthorized() throws Exception {
		mockMvc.perform(options("/api/v1/reservations")
						.header(HttpHeaders.ORIGIN, ALLOWED)
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "X-Custom"))
				.andExpect(status().isForbidden())
				.andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
	}
}
