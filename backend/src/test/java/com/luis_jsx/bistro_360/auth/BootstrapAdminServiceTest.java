package com.luis_jsx.bistro_360.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.auth.application.BootstrapAdminService;
import com.luis_jsx.bistro_360.auth.domain.Role;
import com.luis_jsx.bistro_360.auth.domain.RoleRepository;
import com.luis_jsx.bistro_360.auth.domain.UserRepository;
import com.luis_jsx.bistro_360.config.AdminProperties;

@SpringBootTest
class BootstrapAdminServiceTest extends AbstractIntegrationTest {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private Clock clock;

	@BeforeEach
	void cleanUsers() {
		jdbcTemplate.update("UPDATE refresh_token SET replaced_by_id = NULL");
		jdbcTemplate.update("DELETE FROM refresh_token");
		jdbcTemplate.update("DELETE FROM user_roles");
		jdbcTemplate.update("DELETE FROM users");
	}

	@Test
	void createsTheAdminOnceAndAllowsStartupWhenItAlreadyExists() {
		BootstrapAdminService service = service(" Admin@Bistro360.Local ", "Admin12345");

		service.ensureAdmin();

		var admin = userRepository.findWithRolesByEmail("admin@bistro360.local").orElseThrow();
		assertThat(admin.isEnabled()).isTrue();
		assertThat(admin.getRoles()).extracting(Role::getCode).containsExactly("ADMIN");
		assertThat(passwordEncoder.matches("Admin12345", admin.getPasswordHash())).isTrue();

		service.ensureAdmin();
		assertThat(userRepository.count()).isEqualTo(1);

		service("", "").ensureAdmin();
		assertThat(userRepository.count()).isEqualTo(1);
	}

	@Test
	void failsWhenNoActiveAdminExistsAndCredentialsAreMissingOrInvalid() {
		assertThatThrownBy(() -> service("", "").ensureAdmin())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("APP_ADMIN_EMAIL")
				.hasMessageContaining("APP_ADMIN_PASSWORD");

		assertThatThrownBy(() -> service("admin@bistro360.local", "").ensureAdmin())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("configured together");

		assertThatThrownBy(() -> service("not-an-email", "Admin12345").ensureAdmin())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("valid email");

		assertThatThrownBy(() -> service("admin@bistro360.local", "short").ensureAdmin())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("8 and 72");

		assertThat(userRepository.count()).isZero();
	}

	private BootstrapAdminService service(String email, String password) {
		return new BootstrapAdminService(new AdminProperties(email, password), userRepository, roleRepository,
				passwordEncoder, clock);
	}
}
