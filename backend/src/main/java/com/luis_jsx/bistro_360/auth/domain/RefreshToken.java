package com.luis_jsx.bistro_360.auth.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "refresh_token")
public class RefreshToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "family_id", nullable = false, length = 36)
	private String familyId;

	@Column(name = "token_hash", nullable = false, length = 64)
	private String tokenHash;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(name = "issued_at", nullable = false)
	private LocalDateTime issuedAt;

	@Column(name = "expires_at", nullable = false)
	private LocalDateTime expiresAt;

	@Column(name = "revoked_at")
	private LocalDateTime revokedAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "replaced_by_id")
	private RefreshToken replacedBy;

	@Column(name = "user_agent", length = 255)
	private String userAgent;

	@Column(length = 45)
	private String ip;

	protected RefreshToken() {
	}

	public static RefreshToken issue(String familyId, String tokenHash, User user, LocalDateTime issuedAt,
			LocalDateTime expiresAt, String userAgent, String ip) {
		RefreshToken token = new RefreshToken();
		token.familyId = familyId;
		token.tokenHash = tokenHash;
		token.user = user;
		token.issuedAt = issuedAt;
		token.expiresAt = expiresAt;
		token.userAgent = userAgent;
		token.ip = ip;
		return token;
	}

	public void markRevoked(LocalDateTime now) {
		this.revokedAt = now;
	}

	public void linkReplacement(RefreshToken replacement) {
		this.replacedBy = replacement;
	}

	public Long getId() {
		return id;
	}

	public String getFamilyId() {
		return familyId;
	}

	public String getTokenHash() {
		return tokenHash;
	}

	public User getUser() {
		return user;
	}

	public LocalDateTime getIssuedAt() {
		return issuedAt;
	}

	public LocalDateTime getExpiresAt() {
		return expiresAt;
	}

	public LocalDateTime getRevokedAt() {
		return revokedAt;
	}

	public RefreshToken getReplacedBy() {
		return replacedBy;
	}

	public String getUserAgent() {
		return userAgent;
	}

	public String getIp() {
		return ip;
	}
}
