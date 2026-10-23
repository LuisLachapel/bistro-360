package com.luis_jsx.bistro_360.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import com.luis_jsx.bistro_360.auth.application.IssuedAccessToken;
import com.luis_jsx.bistro_360.auth.application.JwtTokenService;
import com.luis_jsx.bistro_360.auth.application.UserSnapshot;

class JwtConfigTest {

	private static final String SECRET = "0123456789abcdef0123456789abcdef";
	private static final Instant NOW = Instant.parse("2026-10-22T12:00:00Z");
	private static final JwtProperties PROPERTIES = new JwtProperties(
			SECRET, Duration.ofMinutes(15), Duration.ofDays(7));

	@Test
	void issuesAndDecodesTokenWithExpectedClaims() {
		Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
		JwtConfig config = new JwtConfig();
		JwtTokenService tokenService = new JwtTokenService(config.jwtEncoder(PROPERTIES), PROPERTIES, clock);

		IssuedAccessToken issued = tokenService.issue(
				new UserSnapshot(42L, "admin@bistro360.local", "Administrator", List.of("ADMIN", "MANAGER")));

		Jwt jwt = config.jwtDecoder(PROPERTIES, clock).decode(issued.value());

		assertThat(issued.expiresIn()).isEqualTo(900);
		assertThat(jwt.getSubject()).isEqualTo("42");
		assertThat(jwt.getClaimAsString("iss")).isEqualTo(JwtConfig.ISSUER);
		assertThat(jwt.getClaimAsString("email")).isEqualTo("admin@bistro360.local");
		assertThat(jwt.getClaimAsStringList("roles")).containsExactly("ADMIN", "MANAGER");
		assertThat(jwt.getIssuedAt()).isEqualTo(NOW);
		assertThat(jwt.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(15)));
	}

	@Test
	void rejectsExpiredTokenWithoutSleeping() {
		Clock issueClock = Clock.fixed(NOW, ZoneOffset.UTC);
		JwtConfig config = new JwtConfig();
		JwtTokenService tokenService = new JwtTokenService(
				config.jwtEncoder(PROPERTIES), PROPERTIES, issueClock);
		IssuedAccessToken issued = tokenService.issue(
				new UserSnapshot(42L, "admin@bistro360.local", "Administrator", List.of("ADMIN")));

		Clock verificationClock = Clock.fixed(NOW.plus(Duration.ofMinutes(17)), ZoneOffset.UTC);

		assertThatThrownBy(() -> config.jwtDecoder(PROPERTIES, verificationClock).decode(issued.value()))
				.isInstanceOf(JwtValidationException.class);
	}

	@Test
	void rejectsBlankOrShortSecrets() {
		assertThatThrownBy(() -> new JwtProperties(" ", Duration.ofMinutes(15), Duration.ofDays(7)))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("JWT_SECRET");
		assertThatThrownBy(() -> new JwtProperties("short", Duration.ofMinutes(15), Duration.ofDays(7)))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("32 UTF-8 bytes");
	}
}
