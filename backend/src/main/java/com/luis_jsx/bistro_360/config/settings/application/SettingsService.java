package com.luis_jsx.bistro_360.config.settings.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.audit.application.AuditRecorder;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfig;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfigRepository;
import com.luis_jsx.bistro_360.config.settings.dto.RestaurantSettingsResponse;
import com.luis_jsx.bistro_360.config.settings.dto.RestaurantSettingsUpdateRequest;

@Service
public class SettingsService {

	private static final Logger log = LoggerFactory.getLogger(SettingsService.class);
	private static final byte SETTINGS_ID = 1;

	private final RestaurantConfigRepository repository;
	private final SettingsMapper mapper;
	private final AuditRecorder auditRecorder;
	private final Clock clock;

	public SettingsService(RestaurantConfigRepository repository, SettingsMapper mapper,
			AuditRecorder auditRecorder, Clock clock) {
		this.repository = repository;
		this.mapper = mapper;
		this.auditRecorder = auditRecorder;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public RestaurantSettingsResponse get() {
		return mapper.toResponse(find());
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public RestaurantSettingsResponse update(RestaurantSettingsUpdateRequest request) {
		RestaurantConfig config = find();
		if (request.version() == null || !request.version().equals(config.getVersion())) {
			throw new SettingsVersionConflictException();
		}

		String currency = request.currency().trim().toUpperCase(Locale.ROOT);
		try {
			config.update(
					request.timezone(),
					currency,
					request.slotMinutes().shortValue(),
					request.mealDurationMinutes().shortValue(),
					request.reservationHoldMinutes().shortValue(),
					request.cancellationWindowHours().shortValue(),
					request.taxRate(),
					request.tipRate(),
					LocalDateTime.now(clock));
			RestaurantConfig saved = repository.saveAndFlush(config);
			auditRecorder.record("SETTINGS_UPDATE", "SETTINGS", "1", saved.getVersion(), null);
			return mapper.toResponse(saved);
		} catch (OptimisticLockingFailureException ex) {
			throw new SettingsVersionConflictException();
		} catch (DataIntegrityViolationException ex) {
			log.error("Restaurant settings update violated a database constraint", ex);
			throw new SettingsConflictException();
		}
	}

	private RestaurantConfig find() {
		return repository.findById(SETTINGS_ID).orElseThrow(SettingsNotFoundException::new);
	}
}
