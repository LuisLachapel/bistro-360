package com.luis_jsx.bistro_360.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.auth.domain.Role;
import com.luis_jsx.bistro_360.auth.domain.RoleRepository;
import com.luis_jsx.bistro_360.auth.domain.User;
import com.luis_jsx.bistro_360.auth.domain.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractAuthApiTest extends AbstractIntegrationTest {

	protected static final MediaType JSON = MediaType.APPLICATION_JSON;
	protected static final String ADMIN_EMAIL = "admin@bistro360.local";
	protected static final String ADMIN_PASSWORD = "Admin12345";

	@Autowired
	protected MockMvc mockMvc;

	@Autowired
	protected JdbcTemplate jdbcTemplate;

	@Autowired
	protected UserRepository userRepository;

	@Autowired
	protected RoleRepository roleRepository;

	@Autowired
	protected PasswordEncoder passwordEncoder;

	protected User admin;

	@BeforeEach
	void resetAuthData() {
		jdbcTemplate.update("UPDATE refresh_token SET replaced_by_id = NULL");
		jdbcTemplate.update("DELETE FROM refresh_token");
		jdbcTemplate.update("DELETE FROM user_roles");
		jdbcTemplate.update("DELETE FROM users");
		admin = createUser(ADMIN_EMAIL, ADMIN_PASSWORD, "Administrator", "ADMIN");
	}

	protected User createUser(String email, String password, String fullName, String... roleCodes) {
		Set<Role> roles = new LinkedHashSet<>();
		for (String code : roleCodes) {
			roles.add(roleRepository.findByCode(code).orElseThrow());
		}
		User user = User.create(email, passwordEncoder.encode(password), fullName, roles, LocalDateTime.now());
		return userRepository.saveAndFlush(user);
	}

	protected String login(String email, String password) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
						.contentType(JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email, password)))
				.andExpect(status().isOk())
				.andReturn();
		return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
	}

	protected String refreshToken(String email, String password) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
						.contentType(JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email, password)))
				.andExpect(status().isOk())
				.andReturn();
		return JsonPath.read(result.getResponse().getContentAsString(), "$.refreshToken");
	}
}
