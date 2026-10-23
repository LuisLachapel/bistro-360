package com.luis_jsx.bistro_360.auth;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class AdminRoleApiTest extends AbstractAuthApiTest {

	@Test
	void listsTheFixedRoleCatalog() throws Exception {
		mockMvc.perform(get("/api/v1/admin/roles")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(4)))
				.andExpect(jsonPath("$[0].id").value(1))
				.andExpect(jsonPath("$[0].code").value("ADMIN"))
				.andExpect(jsonPath("$[1].code").value("MANAGER"))
				.andExpect(jsonPath("$[2].code").value("HOST"))
				.andExpect(jsonPath("$[3].code").value("WAITER"));
	}

	@Test
	void requiresAdminRole() throws Exception {
		mockMvc.perform(get("/api/v1/admin/roles"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

		mockMvc.perform(get("/api/v1/admin/roles")
						.with(user("manager").roles("MANAGER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	@Test
	void rejectsEveryMutationWithMethodNotAllowed() throws Exception {
		mockMvc.perform(post("/api/v1/admin/roles")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"code":"OWNER","name":"Owner"}
								"""))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));

		mockMvc.perform(put("/api/v1/admin/roles/1")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("{}"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));

		mockMvc.perform(patch("/api/v1/admin/roles/1")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("{}"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));

		mockMvc.perform(delete("/api/v1/admin/roles/1")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
	}
}
