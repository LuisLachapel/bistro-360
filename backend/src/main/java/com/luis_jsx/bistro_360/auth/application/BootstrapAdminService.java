package com.luis_jsx.bistro_360.auth.application;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.luis_jsx.bistro_360.auth.domain.Role;
import com.luis_jsx.bistro_360.auth.domain.RoleRepository;
import com.luis_jsx.bistro_360.auth.domain.User;
import com.luis_jsx.bistro_360.auth.domain.UserRepository;
import com.luis_jsx.bistro_360.config.AdminProperties;

@Service
public class BootstrapAdminService {

	private static final Logger log = LoggerFactory.getLogger(BootstrapAdminService.class);
	private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

	private final AdminProperties properties;
	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final PasswordEncoder passwordEncoder;
	private final Clock clock;

	public BootstrapAdminService(AdminProperties properties, UserRepository userRepository,
			RoleRepository roleRepository, PasswordEncoder passwordEncoder, Clock clock) {
		this.properties = properties;
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.passwordEncoder = passwordEncoder;
		this.clock = clock;
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void ensureAdmin() {
		boolean hasEmail = StringUtils.hasText(properties.email());
		boolean hasPassword = StringUtils.hasText(properties.password());

		if (!hasEmail && !hasPassword) {
			if (userRepository.existsActiveAdmin()) {
				log.warn("No bootstrap administrator credentials configured; an active administrator already exists");
				return;
			}
			throw new IllegalStateException(
					"APP_ADMIN_EMAIL and APP_ADMIN_PASSWORD are required when no active administrator exists");
		}
		if (!hasEmail || !hasPassword) {
			throw new IllegalStateException("APP_ADMIN_EMAIL and APP_ADMIN_PASSWORD must be configured together");
		}

		String email = properties.email().trim().toLowerCase(Locale.ROOT);
		String password = properties.password();
		if (!EMAIL_PATTERN.matcher(email).matches()) {
			throw new IllegalStateException("APP_ADMIN_EMAIL is not a valid email address");
		}
		if (!isValidPassword(password)) {
			throw new IllegalStateException(
					"APP_ADMIN_PASSWORD must contain between 8 and 72 characters and at most 72 UTF-8 bytes");
		}
		if (userRepository.findByEmail(email).isPresent()) {
			return;
		}

		Role admin = roleRepository.findByCode("ADMIN")
				.orElseThrow(() -> new IllegalStateException("ADMIN role is missing"));
		User user = User.create(email, passwordEncoder.encode(password), "Administrator", Set.of(admin),
				LocalDateTime.now(clock));
		userRepository.saveAndFlush(user);
		log.info("Bootstrap administrator created");
	}

	private static boolean isValidPassword(String password) {
		return password.length() >= 8
				&& password.length() <= 72
				&& password.getBytes(StandardCharsets.UTF_8).length <= 72;
	}
}
