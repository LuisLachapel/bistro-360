package com.luis_jsx.bistro_360.auth;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.luis_jsx.bistro_360.auth.application.RefreshTokenService;

class AuthApiTest extends AbstractAuthApiTest {

	@Test
	void loginReturnsTokensAndCurrentUser() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(JSON)
						.content("""
								{"email":"  Admin@Bistro360.Local ","password":"Admin12345"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.expiresIn").value(900))
				.andExpect(jsonPath("$.accessToken").value(containsString(".")))
				.andExpect(jsonPath("$.refreshToken").isNotEmpty())
				.andExpect(jsonPath("$.user.email").value(ADMIN_EMAIL))
				.andExpect(jsonPath("$.user.roles", hasItem("ADMIN")))
				.andExpect(jsonPath("$.user.password").doesNotExist())
				.andExpect(jsonPath("$.user.passwordHash").doesNotExist());
	}

	@Test
	void loginIgnoresClientSuppliedRoles() throws Exception {
		createUser("host@bistro360.local", "Host12345", "Host", "HOST");

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(JSON)
						.content("""
								{"email":"host@bistro360.local","password":"Host12345","roles":["ADMIN"]}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.user.roles", hasItem("HOST")))
				.andExpect(jsonPath("$.user.roles", not(hasItem("ADMIN"))));
	}

	@Test
	void loginRejectsWrongPasswordUnknownEmailAndDisabledUser() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(JSON)
						.content("""
								{"email":"admin@bistro360.local","password":"Wrong12345"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.detail").value("Invalid credentials"));

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(JSON)
						.content("""
								{"email":"nobody@bistro360.local","password":"Wrong12345"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));

		var disabled = createUser("disabled@bistro360.local", "Disabled12345", "Disabled", "WAITER");
		disabled.changeEnabled(false, java.time.LocalDateTime.now());
		userRepository.saveAndFlush(disabled);

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(JSON)
						.content("""
								{"email":"disabled@bistro360.local","password":"Disabled12345"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
	}

	@Test
	void meReturnsCurrentUserAndRequiresAuthentication() throws Exception {
		String accessToken = login(ADMIN_EMAIL, ADMIN_PASSWORD);

		mockMvc.perform(get("/api/v1/auth/me")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(ADMIN_EMAIL))
				.andExpect(jsonPath("$.roles", hasItem("ADMIN")));

		mockMvc.perform(get("/api/v1/auth/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

		mockMvc.perform(get("/api/v1/auth/me")
						.header(HttpHeaders.AUTHORIZATION, "Bearer malformed-token"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void disabledUserCannotUseMeWithStillValidAccessToken() throws Exception {
		var user = createUser("waiter@bistro360.local", "Waiter12345", "Waiter", "WAITER");
		String accessToken = login(user.getEmail(), "Waiter12345");

		user.changeEnabled(false, java.time.LocalDateTime.now());
		userRepository.saveAndFlush(user);

		mockMvc.perform(get("/api/v1/auth/me")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void refreshRotatesAndAllowsGraceReuse() throws Exception {
		String first = refreshToken(ADMIN_EMAIL, ADMIN_PASSWORD);

		MvcResult rotated = mockMvc.perform(post("/api/v1/auth/refresh")
						.contentType(JSON)
						.content("""
								{"refreshToken":"%s"}
								""".formatted(first)))
				.andExpect(status().isOk())
				.andReturn();
		String second = JsonPath.read(rotated.getResponse().getContentAsString(), "$.refreshToken");

		mockMvc.perform(post("/api/v1/auth/refresh")
						.contentType(JSON)
						.content("""
								{"refreshToken":"%s"}
								""".formatted(first)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.refreshToken").value(not(second)));
	}

	@Test
	void reuseOutsideGraceRevokesFamily() throws Exception {
		String first = refreshToken(ADMIN_EMAIL, ADMIN_PASSWORD);

		MvcResult rotated = mockMvc.perform(post("/api/v1/auth/refresh")
						.contentType(JSON)
						.content("""
								{"refreshToken":"%s"}
								""".formatted(first)))
				.andExpect(status().isOk())
				.andReturn();
		String second = JsonPath.read(rotated.getResponse().getContentAsString(), "$.refreshToken");

		jdbcTemplate.update("""
				UPDATE refresh_token
				SET revoked_at = DATE_SUB(NOW(6), INTERVAL 1 MINUTE)
				WHERE token_hash = ?
				""", RefreshTokenService.hash(first));

		mockMvc.perform(post("/api/v1/auth/refresh")
						.contentType(JSON)
						.content("""
								{"refreshToken":"%s"}
								""".formatted(first)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("REFRESH_TOKEN_REUSED"));

		mockMvc.perform(post("/api/v1/auth/refresh")
						.contentType(JSON)
						.content("""
								{"refreshToken":"%s"}
								""".formatted(second)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));
	}

	@Test
	void refreshRejectsUnknownToken() throws Exception {
		mockMvc.perform(post("/api/v1/auth/refresh")
						.contentType(JSON)
						.content("""
								{"refreshToken":"unknown-token"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));
	}

	@Test
	void logoutRevokesOnlyTheAuthenticatedUsersFamily() throws Exception {
		var host = createUser("host@bistro360.local", "Host12345", "Host", "HOST");
		String adminAccess = login(ADMIN_EMAIL, ADMIN_PASSWORD);
		String hostAccess = login(host.getEmail(), "Host12345");
		String hostRefresh = refreshToken(host.getEmail(), "Host12345");

		mockMvc.perform(post("/api/v1/auth/logout")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccess)
						.contentType(JSON)
						.content("""
								{"refreshToken":"%s"}
								""".formatted(hostRefresh)))
				.andExpect(status().isNoContent());

		MvcResult rotated = mockMvc.perform(post("/api/v1/auth/refresh")
						.contentType(JSON)
						.content("""
								{"refreshToken":"%s"}
								""".formatted(hostRefresh)))
				.andExpect(status().isOk())
				.andReturn();
		String hostRefresh2 = JsonPath.read(rotated.getResponse().getContentAsString(), "$.refreshToken");

		mockMvc.perform(post("/api/v1/auth/logout")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + hostAccess)
						.contentType(JSON)
						.content("""
								{"refreshToken":"%s"}
								""".formatted(hostRefresh2)))
				.andExpect(status().isNoContent());

		mockMvc.perform(post("/api/v1/auth/refresh")
						.contentType(JSON)
						.content("""
								{"refreshToken":"%s"}
								""".formatted(hostRefresh2)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));
	}

	@Test
	void logoutAllRevokesEveryFamilyAndIsIdempotent() throws Exception {
		String accessToken = login(ADMIN_EMAIL, ADMIN_PASSWORD);
		String first = refreshToken(ADMIN_EMAIL, ADMIN_PASSWORD);
		String second = refreshToken(ADMIN_EMAIL, ADMIN_PASSWORD);

		mockMvc.perform(post("/api/v1/auth/logout-all")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
				.andExpect(status().isNoContent());

		for (String refresh : new String[] { first, second }) {
			mockMvc.perform(post("/api/v1/auth/refresh")
							.contentType(JSON)
							.content("""
									{"refreshToken":"%s"}
									""".formatted(refresh)))
					.andExpect(status().isUnauthorized())
					.andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));
		}
	}

	@Test
	void adminRoutesRequireAdminRole() throws Exception {
		var manager = createUser("manager@bistro360.local", "Manager12345", "Manager", "MANAGER");
		String managerAccess = login(manager.getEmail(), "Manager12345");
		String adminAccess = login(ADMIN_EMAIL, ADMIN_PASSWORD);

		mockMvc.perform(get("/api/v1/admin/users")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + managerAccess))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		mockMvc.perform(get("/api/v1/admin/users")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccess))
				.andExpect(status().isOk());
	}

	@Test
	void loginRejectsMissingFieldsAndUnsupportedMethod() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors").isArray());

		mockMvc.perform(get("/api/v1/auth/login"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
	}
}
