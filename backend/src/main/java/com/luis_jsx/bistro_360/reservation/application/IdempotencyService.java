package com.luis_jsx.bistro_360.reservation.application;

import java.sql.Types;
import java.time.LocalDateTime;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.reservation.domain.IdempotencyKey;
import com.luis_jsx.bistro_360.reservation.domain.IdempotencyKeyRepository;

/**
 * Claim atómico de idempotencia sobre `idempotency_key` con
 * `UNIQUE (scope, key_value)`:
 * - filas nuevas → claim en `PROCESSING`;
 * - misma clave y hash, `COMPLETED` → replay exacto;
 * - misma clave y hash, `PROCESSING` → `IDEMPOTENCY_IN_PROGRESS`;
 * - misma clave y otro hash → `IDEMPOTENCY_KEY_REUSED`;
 * - fila vencida → purgada y la clave queda reutilizable.
 *
 * El INSERT se hace con `JdbcTemplate` (no con JPA): si viola el UNIQUE,
 * la excepción queda catchable sin envenenar el persistence context de
 * Hibernate (con `saveAndFlush` la sesión queda marcada rollback-only y
 * el commit final falla con `UnexpectedRollbackException`).
 */
@Service
public class IdempotencyService {

	private static final String INSERT_CLAIM = """
			INSERT INTO idempotency_key (scope, key_value, request_hash, state, created_at, expires_at)
			VALUES (?, ?, ?, 'PROCESSING', ?, ?)
			""";

	private final IdempotencyKeyRepository repository;
	private final JdbcTemplate jdbcTemplate;

	public IdempotencyService(IdempotencyKeyRepository repository, JdbcTemplate jdbcTemplate) {
		this.repository = repository;
		this.jdbcTemplate = jdbcTemplate;
	}

	public record ClaimResult(IdempotencyKey claimed, Integer replayStatus, String replayBody) {

		public boolean replay() {
			return replayStatus != null;
		}
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public ClaimResult claim(String scope, String keyValue, String requestHash, LocalDateTime now,
			int ttlMinutes) {
		LocalDateTime expiresAt = now.plusMinutes(ttlMinutes);
		try {
			jdbcTemplate.update(INSERT_CLAIM, ps -> {
				ps.setString(1, scope);
				ps.setString(2, keyValue);
				ps.setString(3, requestHash);
				ps.setObject(4, now, Types.TIMESTAMP);
				ps.setObject(5, expiresAt, Types.TIMESTAMP);
			});
			// Re-cargamos vía JPA para obtener la entidad con su id.
			IdempotencyKey claimed = repository.findByScopeAndKeyValue(scope, keyValue).orElseThrow();
			return new ClaimResult(claimed, null, null);
		} catch (DataIntegrityViolationException ex) {
			IdempotencyKey existing = repository.findByScopeAndKeyValue(scope, keyValue).orElse(null);
			if (existing != null && existing.isExpired(now)) {
				repository.delete(existing);
				repository.flush();
				jdbcTemplate.update(INSERT_CLAIM, ps -> {
					ps.setString(1, scope);
					ps.setString(2, keyValue);
					ps.setString(3, requestHash);
					ps.setObject(4, now, Types.TIMESTAMP);
					ps.setObject(5, expiresAt, Types.TIMESTAMP);
				});
				IdempotencyKey claimed = repository.findByScopeAndKeyValue(scope, keyValue).orElseThrow();
				return new ClaimResult(claimed, null, null);
			}
			if (existing != null && existing.matches(requestHash)) {
				if (existing.isCompleted()) {
					return new ClaimResult(null, existing.getResponseStatus(), existing.getResponseBody());
				}
				throw new IdempotencyInProgressException();
			}
			throw new IdempotencyKeyReuseException();
		}
	}

	@Transactional
	public void complete(IdempotencyKey key, int responseStatus, String responseBody, LocalDateTime now) {
		key.complete(responseStatus, responseBody, now);
		repository.save(key);
	}
}
