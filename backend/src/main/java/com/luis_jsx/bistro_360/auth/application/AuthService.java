package com.luis_jsx.bistro_360.auth.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.audit.application.AuditRecorder;
import com.luis_jsx.bistro_360.audit.application.CurrentActor;
import com.luis_jsx.bistro_360.auth.domain.User;
import com.luis_jsx.bistro_360.auth.domain.UserRepository;
import com.luis_jsx.bistro_360.auth.dto.ClientInfo;
import com.luis_jsx.bistro_360.auth.dto.LoginRequest;
import com.luis_jsx.bistro_360.auth.dto.LogoutRequest;
import com.luis_jsx.bistro_360.auth.dto.MeResponse;
import com.luis_jsx.bistro_360.auth.dto.RefreshRequest;
import com.luis_jsx.bistro_360.auth.dto.TokenResponse;

@Service
public class AuthService {

	private final UserRepository userRepository;
	private final RefreshTokenService refreshTokenService;
	private final JwtTokenService jwtTokenService;
	private final UserMapper userMapper;
	private final AuditRecorder auditRecorder;
	private final PasswordEncoder passwordEncoder;
	private final Clock clock;
	private final String dummyPasswordHash;

	public AuthService(UserRepository userRepository, RefreshTokenService refreshTokenService,
			JwtTokenService jwtTokenService, UserMapper userMapper, AuditRecorder auditRecorder,
			PasswordEncoder passwordEncoder, Clock clock) {
		this.userRepository = userRepository;
		this.refreshTokenService = refreshTokenService;
		this.jwtTokenService = jwtTokenService;
		this.userMapper = userMapper;
		this.auditRecorder = auditRecorder;
		this.passwordEncoder = passwordEncoder;
		this.clock = clock;
		this.dummyPasswordHash = passwordEncoder.encode("dummy-password-value");
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public TokenResponse login(LoginRequest request, ClientInfo clientInfo) {
		String email = request.email().trim().toLowerCase(Locale.ROOT);
		User user = userRepository.findWithRolesByEmail(email).orElse(null);
		if (user == null) {
			passwordEncoder.matches(request.password(), dummyPasswordHash);
			throw new InvalidCredentialsException();
		}
		if (!user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw new InvalidCredentialsException();
		}

		userRepository.updateLastLoginAt(user.getId(), LocalDateTime.now(clock));
		UserSnapshot snapshot = UserSnapshot.from(user);
		IssuedAccessToken access = jwtTokenService.issue(snapshot);
		String refreshToken = refreshTokenService.issue(user, clientInfo);
		auditRecorder.record(new CurrentActor.Actor(user.getId(), user.getEmail()), "LOGIN", "USER",
				String.valueOf(user.getId()), null,
				"roles=" + String.join(",", snapshot.roles()));
		return TokenResponse.bearer(access.value(), access.expiresIn(), refreshToken,
				userMapper.toSummary(snapshot));
	}

	public TokenResponse refresh(RefreshRequest request, ClientInfo clientInfo) {
		RotationResult result = refreshTokenService.rotate(request.refreshToken(), clientInfo);
		if (result.status() == RotationResult.Status.REUSED) {
			throw new RefreshTokenReusedException();
		}
		if (result.status() == RotationResult.Status.INVALID) {
			throw new RefreshTokenInvalidException();
		}
		IssuedAccessToken access = jwtTokenService.issue(result.user());
		return TokenResponse.bearer(access.value(), access.expiresIn(), result.refreshToken(),
				userMapper.toSummary(result.user()));
	}

	public void logout(LogoutRequest request, Long userId) {
		refreshTokenService.revokeOwned(request.refreshToken(), userId);
	}

	public void logoutAll(Long userId) {
		refreshTokenService.revokeAll(userId);
	}

	@Transactional(readOnly = true)
	public MeResponse me(Long userId) {
		User user = userRepository.findWithRolesById(userId).orElse(null);
		if (user == null) {
			throw new UsernameNotFoundException("User not found");
		}
		if (!user.isEnabled()) {
			throw new DisabledException("User is disabled");
		}
		return userMapper.toMe(UserSnapshot.from(user));
	}
}
