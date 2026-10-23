package com.luis_jsx.bistro_360.auth.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.auth.domain.RefreshToken;
import com.luis_jsx.bistro_360.auth.domain.RefreshTokenRepository;
import com.luis_jsx.bistro_360.auth.domain.User;
import com.luis_jsx.bistro_360.auth.domain.UserRepository;
import com.luis_jsx.bistro_360.auth.dto.ClientInfo;
import com.luis_jsx.bistro_360.config.JwtProperties;

@Service
public class RefreshTokenService {

	private static final int TOKEN_BYTES = 32;
	private static final long GRACE_SECONDS = 30;

	private final RefreshTokenRepository refreshTokenRepository;
	private final UserRepository userRepository;
	private final JwtProperties properties;
	private final Clock clock;
	private final SecureRandom secureRandom = new SecureRandom();

	public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, UserRepository userRepository,
			JwtProperties properties, Clock clock) {
		this.refreshTokenRepository = refreshTokenRepository;
		this.userRepository = userRepository;
		this.properties = properties;
		this.clock = clock;
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public String issue(User user, ClientInfo clientInfo) {
		LocalDateTime now = now();
		String familyId = UUID.randomUUID().toString();
		return createToken(familyId, user, clientInfo, now).rawToken();
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public RotationResult rotate(String rawToken, ClientInfo clientInfo) {
		LocalDateTime now = now();
		RefreshToken token = refreshTokenRepository.findByTokenHashForUpdate(hash(rawToken))
				.orElse(null);
		if (token == null || !token.getExpiresAt().isAfter(now)) {
			return RotationResult.invalid();
		}

		if (token.getRevokedAt() != null) {
			if (token.getReplacedBy() != null) {
				if (!now.isAfter(token.getRevokedAt().plusSeconds(GRACE_SECONDS))) {
					User user = loadUser(token);
					if (!user.isEnabled()) {
						refreshTokenRepository.revokeFamily(token.getFamilyId(), now);
						return RotationResult.invalid();
					}
					IssuedRefresh issued = createToken(token.getFamilyId(), user, clientInfo, now);
					token.linkReplacement(issued.token());
					refreshTokenRepository.saveAndFlush(token);
					return RotationResult.rotated(issued.rawToken(), UserSnapshot.from(user));
				}
				refreshTokenRepository.revokeFamily(token.getFamilyId(), now);
				return RotationResult.reused();
			}
			return RotationResult.invalid();
		}

		User user = loadUser(token);
		if (!user.isEnabled()) {
			refreshTokenRepository.revokeFamily(token.getFamilyId(), now);
			return RotationResult.invalid();
		}

		token.markRevoked(now);
		IssuedRefresh issued = createToken(token.getFamilyId(), user, clientInfo, now);
		token.linkReplacement(issued.token());
		refreshTokenRepository.saveAndFlush(token);
		return RotationResult.rotated(issued.rawToken(), UserSnapshot.from(user));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void revokeOwned(String rawToken, Long userId) {
		RefreshToken token = refreshTokenRepository.findByTokenHash(hash(rawToken)).orElse(null);
		if (token == null || !token.getUser().getId().equals(userId) || token.getRevokedAt() != null) {
			return;
		}
		refreshTokenRepository.revokeFamily(token.getFamilyId(), now());
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void revokeAll(Long userId) {
		refreshTokenRepository.revokeAllByUserId(userId, now());
	}

	public static String hash(String rawToken) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(rawToken.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 is not available", ex);
		}
	}

	private User loadUser(RefreshToken token) {
		return userRepository.findWithRolesById(token.getUser().getId())
				.orElseThrow(RefreshTokenInvalidException::new);
	}

	private IssuedRefresh createToken(String familyId, User user, ClientInfo clientInfo, LocalDateTime now) {
		byte[] bytes = new byte[TOKEN_BYTES];
		secureRandom.nextBytes(bytes);
		String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		RefreshToken token = RefreshToken.issue(
				familyId,
				hash(rawToken),
				user,
				now,
				now.plus(properties.refreshTtl()),
				clientInfo == null ? null : clientInfo.userAgent(),
				clientInfo == null ? null : clientInfo.ip());
		return new IssuedRefresh(rawToken, refreshTokenRepository.saveAndFlush(token));
	}

	private LocalDateTime now() {
		return LocalDateTime.now(clock);
	}

	private record IssuedRefresh(String rawToken, RefreshToken token) {
	}
}
