package com.luis_jsx.bistro_360.config.settings;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import com.luis_jsx.bistro_360.audit.application.AuditRecorder;
import com.luis_jsx.bistro_360.audit.application.CurrentActor;
import com.luis_jsx.bistro_360.config.settings.application.SettingsConflictException;
import com.luis_jsx.bistro_360.config.settings.application.SettingsMapper;
import com.luis_jsx.bistro_360.config.settings.application.SettingsNotFoundException;
import com.luis_jsx.bistro_360.config.settings.application.SettingsService;
import com.luis_jsx.bistro_360.config.settings.application.SettingsVersionConflictException;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfig;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfigRepository;
import com.luis_jsx.bistro_360.config.settings.dto.RestaurantSettingsUpdateRequest;

class SettingsServiceTest {

	private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-22T12:00:00Z"), ZoneOffset.UTC);

	private RestaurantConfigRepository repository;
	private RestaurantConfig config;
	private SettingsService service;

	@BeforeEach
	void setUp() {
		repository = mock(RestaurantConfigRepository.class);
		config = mock(RestaurantConfig.class);
		service = new SettingsService(repository, new SettingsMapper(), noopAuditRecorder(), CLOCK);
	}

	/** Los tests unitarios no auditan: recorder no-op. */
	private AuditRecorder noopAuditRecorder() {
		return new AuditRecorder(null, null, CLOCK) {
			@Override
			public void record(String action, String resourceType, String resourceId, Integer resourceVersion,
					String detail) {
			}

			@Override
			public void record(CurrentActor.Actor actor, String action, String resourceType, String resourceId,
					Integer resourceVersion, String detail) {
			}
		};
	}

	@Test
	void getThrowsNotFoundWhenSeedRowIsMissing() {
		when(repository.findById((byte) 1)).thenReturn(Optional.empty());

		assertThatThrownBy(service::get).isInstanceOf(SettingsNotFoundException.class);
	}

	@Test
	void staleVersionIsRejectedBeforeMutatingOrSaving() {
		when(repository.findById((byte) 1)).thenReturn(Optional.of(config));
		when(config.getVersion()).thenReturn(0);

		assertThatThrownBy(() -> service.update(request(1)))
				.isInstanceOf(SettingsVersionConflictException.class);
		verify(config, never()).update(
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.anyShort(),
				org.mockito.ArgumentMatchers.anyShort(),
				org.mockito.ArgumentMatchers.anyShort(),
				org.mockito.ArgumentMatchers.anyShort(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any());
		verify(repository, never()).saveAndFlush(config);
	}

	@Test
	void optimisticLockIsTranslatedToSettingsVersionConflict() {
		when(repository.findById((byte) 1)).thenReturn(Optional.of(config));
		when(config.getVersion()).thenReturn(0);
		when(repository.saveAndFlush(config))
				.thenThrow(new ObjectOptimisticLockingFailureException(RestaurantConfig.class, 1));

		assertThatThrownBy(() -> service.update(request(0)))
				.isInstanceOf(SettingsVersionConflictException.class);
	}

	@Test
	void integrityViolationIsTranslatedToSettingsConflict() {
		when(repository.findById((byte) 1)).thenReturn(Optional.of(config));
		when(config.getVersion()).thenReturn(0);
		when(repository.saveAndFlush(config))
				.thenThrow(new DataIntegrityViolationException("constraint detail"));

		assertThatThrownBy(() -> service.update(request(0)))
				.isInstanceOf(SettingsConflictException.class)
				.hasMessageNotContaining("constraint detail");
	}

	private static RestaurantSettingsUpdateRequest request(int version) {
		return new RestaurantSettingsUpdateRequest(
				"America/Santo_Domingo",
				"DOP",
				30,
				90,
				15,
				24,
				new BigDecimal("0.1800"),
				new BigDecimal("0.1000"),
				version);
	}
}
