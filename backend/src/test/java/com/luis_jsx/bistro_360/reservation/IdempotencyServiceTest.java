package com.luis_jsx.bistro_360.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import com.luis_jsx.bistro_360.reservation.application.IdempotencyInProgressException;
import com.luis_jsx.bistro_360.reservation.application.IdempotencyKeyReuseException;
import com.luis_jsx.bistro_360.reservation.application.IdempotencyService;
import com.luis_jsx.bistro_360.reservation.domain.IdempotencyKey;
import com.luis_jsx.bistro_360.reservation.domain.IdempotencyKeyRepository;

class IdempotencyServiceTest {

	private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 3, 12, 0);

	private IdempotencyKeyRepository repository;
	private JdbcTemplate jdbcTemplate;
	private IdempotencyService service;

	@BeforeEach
	void setUp() {
		repository = mock(IdempotencyKeyRepository.class);
		jdbcTemplate = mock(JdbcTemplate.class);
		service = new IdempotencyService(repository, jdbcTemplate);
	}

	private void insertSucceeds(String scope, String keyValue, String hash) {
		// La fila la "devuelve" el re-lookup tras el insert de JdbcTemplate.
		when(repository.findByScopeAndKeyValue(scope, keyValue))
				.thenReturn(Optional.of(IdempotencyKey.claim(scope, keyValue, hash, 30, NOW)));
	}

	@Test
	void freshClaimReturnsProcessingRow() {
		insertSucceeds("reservation.create", "KEY-1", "abc");

		IdempotencyService.ClaimResult result = service.claim("reservation.create", "KEY-1", "abc", NOW, 30);

		assertThat(result.replay()).isFalse();
		assertThat(result.claimed().getScope()).isEqualTo("reservation.create");
		assertThat(result.claimed().getKeyValue()).isEqualTo("KEY-1");
		assertThat(result.claimed().getRequestHash()).isEqualTo("abc");
		assertThat(result.claimed().getState()).isEqualTo(IdempotencyKey.State.PROCESSING);
	}

	@Test
	void completedSameHashReplaysExactBodyAndStatus() {
		IdempotencyKey existing = IdempotencyKey.claim("reservation.create", "KEY-1", "abc", 30,
				NOW.minusMinutes(5));
		existing.complete(201, "{\"code\":\"X\"}", NOW.minusMinutes(1));
		doThrow(new DataIntegrityViolationException("dup")).when(jdbcTemplate).update(any(String.class),
				any(org.springframework.jdbc.core.PreparedStatementSetter.class));
		when(repository.findByScopeAndKeyValue("reservation.create", "KEY-1")).thenReturn(Optional.of(existing));

		IdempotencyService.ClaimResult result = service.claim("reservation.create", "KEY-1", "abc", NOW, 30);

		assertThat(result.replay()).isTrue();
		assertThat(result.replayStatus()).isEqualTo(201);
		assertThat(result.replayBody()).isEqualTo("{\"code\":\"X\"}");
	}

	@Test
	void sameHashStillProcessingThrowsInProgress() {
		IdempotencyKey existing = IdempotencyKey.claim("reservation.create", "KEY-1", "abc", 30, NOW);
		doThrow(new DataIntegrityViolationException("dup")).when(jdbcTemplate).update(any(String.class),
				any(org.springframework.jdbc.core.PreparedStatementSetter.class));
		when(repository.findByScopeAndKeyValue("reservation.create", "KEY-1")).thenReturn(Optional.of(existing));

		assertThatThrownBy(() -> service.claim("reservation.create", "KEY-1", "abc", NOW, 30))
				.isInstanceOf(IdempotencyInProgressException.class);
	}

	@Test
	void sameKeyDifferentHashThrowsKeyReuse() {
		IdempotencyKey existing = IdempotencyKey.claim("reservation.create", "KEY-1", "aaa", 30, NOW);
		doThrow(new DataIntegrityViolationException("dup")).when(jdbcTemplate).update(any(String.class),
				any(org.springframework.jdbc.core.PreparedStatementSetter.class));
		when(repository.findByScopeAndKeyValue("reservation.create", "KEY-1")).thenReturn(Optional.of(existing));

		assertThatThrownBy(() -> service.claim("reservation.create", "KEY-1", "bbb", NOW, 30))
				.isInstanceOf(IdempotencyKeyReuseException.class);
	}

	@Test
	void expiredRowIsPurgedAndKeyIsReclaimed() {
		IdempotencyKey expired = IdempotencyKey.claim("reservation.create", "KEY-1", "old", 30,
				NOW.minusMinutes(60)); // expiresAt = now-30 → vencida
		// Primer insert golpea el UNIQUE; el segundo (tras purgar) tiene éxito.
		AtomicInteger inserts = new AtomicInteger();
		org.mockito.Mockito.doAnswer(inv -> {
			if (inserts.getAndIncrement() == 0) {
				throw new DataIntegrityViolationException("dup");
			}
			return null;
		}).when(jdbcTemplate).update(any(String.class),
				any(org.springframework.jdbc.core.PreparedStatementSetter.class));
		when(repository.findByScopeAndKeyValue("reservation.create", "KEY-1"))
				.thenReturn(Optional.of(expired))
				.thenReturn(Optional.of(IdempotencyKey.claim("reservation.create", "KEY-1", "abc", 30, NOW)));

		IdempotencyService.ClaimResult result = service.claim("reservation.create", "KEY-1", "abc", NOW, 30);

		assertThat(result.replay()).isFalse();
		assertThat(result.claimed().getRequestHash()).isEqualTo("abc");
		verify(repository).delete(expired);
		org.mockito.Mockito.verify(jdbcTemplate, org.mockito.Mockito.times(2)).update(any(String.class),
				any(org.springframework.jdbc.core.PreparedStatementSetter.class));
	}

	@Test
	void completeMarksRowCompletedWithBody() {
		IdempotencyKey claimed = IdempotencyKey.claim("reservation.create", "KEY-1", "abc", 30, NOW);
		when(repository.save(any(IdempotencyKey.class))).thenAnswer(invocation -> invocation.getArgument(0));

		service.complete(claimed, 201, "{}", NOW.plusSeconds(2));

		assertThat(claimed.isCompleted()).isTrue();
		assertThat(claimed.getResponseStatus()).isEqualTo(201);
		assertThat(claimed.getResponseBody()).isEqualTo("{}");
	}
}
