package com.luis_jsx.bistro_360.reservation.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "idempotency_key")
public class IdempotencyKey {

	public enum State {
		PROCESSING, COMPLETED
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 40)
	private String scope;

	@Column(name = "key_value", nullable = false, length = 80)
	private String keyValue;

	@Column(name = "request_hash", nullable = false, length = 64)
	private String requestHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private State state;

	@Column(name = "response_status", columnDefinition = "SMALLINT")
	private Integer responseStatus;

	@Column(name = "response_body", columnDefinition = "json")
	private String responseBody;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "completed_at")
	private LocalDateTime completedAt;

	@Column(name = "expires_at", nullable = false)
	private LocalDateTime expiresAt;

	protected IdempotencyKey() {
	}

	/**
	 * Claim en `PROCESSING`; la fila que la gana decide el `UNIQUE (scope, key_value)`.
	 */
	public static IdempotencyKey claim(String scope, String keyValue, String requestHash, int ttlMinutes,
			LocalDateTime now) {
		IdempotencyKey key = new IdempotencyKey();
		key.scope = scope;
		key.keyValue = keyValue;
		key.requestHash = requestHash;
		key.state = State.PROCESSING;
		key.createdAt = now;
		key.expiresAt = now.plusMinutes(ttlMinutes);
		return key;
	}

	public boolean matches(String requestHash) {
		return this.requestHash.equals(requestHash);
	}

	public boolean isExpired(LocalDateTime now) {
		return expiresAt.isBefore(now);
	}

	public boolean isCompleted() {
		return state == State.COMPLETED;
	}

	public void complete(int responseStatus, String responseBody, LocalDateTime now) {
		this.state = State.COMPLETED;
		this.responseStatus = responseStatus;
		this.responseBody = responseBody;
		this.completedAt = now;
	}

	public String getScope() {
		return scope;
	}

	public String getKeyValue() {
		return keyValue;
	}

	public String getRequestHash() {
		return requestHash;
	}

	public State getState() {
		return state;
	}

	public Integer getResponseStatus() {
		return responseStatus;
	}

	public String getResponseBody() {
		return responseBody;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getCompletedAt() {
		return completedAt;
	}

	public LocalDateTime getExpiresAt() {
		return expiresAt;
	}
}
