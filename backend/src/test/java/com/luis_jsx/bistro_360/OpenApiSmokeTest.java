package com.luis_jsx.bistro_360;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiSmokeTest extends AbstractIntegrationTest {

	@Autowired
	MockMvc mockMvc;

	@Test
	@WithMockUser(roles = "ADMIN")
	void openApiAndSwaggerLoad() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
				.andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
				.andExpect(jsonPath("$.paths['/api/v1/admin/settings'].get").exists())
				.andExpect(jsonPath("$.paths['/api/v1/admin/settings'].put").exists())
				.andExpect(jsonPath("$.paths['/api/v1/admin/settings'].get.security[0].bearerAuth").exists())
				.andExpect(jsonPath("$.paths['/api/v1/admin/settings'].put.security[0].bearerAuth").exists())
				.andExpect(jsonPath("$.components.schemas.RestaurantSettingsResponse").exists())
				.andExpect(jsonPath("$.components.schemas.RestaurantSettingsUpdateRequest").exists())
				.andExpect(jsonPath("$.paths['/api/v1/auth/login'].post").exists())
				.andExpect(jsonPath("$.paths['/api/v1/auth/refresh'].post").exists())
				.andExpect(jsonPath("$.paths['/api/v1/auth/logout'].post.security[0].bearerAuth").exists())
				.andExpect(jsonPath("$.paths['/api/v1/auth/me'].get").exists())
				.andExpect(jsonPath("$.paths['/api/v1/admin/users'].get").exists())
				.andExpect(jsonPath("$.paths['/api/v1/admin/users/{id}/roles'].put").exists())
				.andExpect(jsonPath("$.paths['/api/v1/admin/roles'].get").exists())
				.andExpect(jsonPath("$.components.schemas.TokenResponse").exists())
				.andExpect(jsonPath("$.components.schemas.UserResponse").exists());
		mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
	}
}
