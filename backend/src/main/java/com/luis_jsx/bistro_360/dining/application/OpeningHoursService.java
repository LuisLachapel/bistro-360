package com.luis_jsx.bistro_360.dining.application;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.audit.application.AuditRecorder;
import com.luis_jsx.bistro_360.dining.domain.OpeningHours;
import com.luis_jsx.bistro_360.dining.domain.OpeningHoursRepository;
import com.luis_jsx.bistro_360.dining.dto.OpeningHoursCreateRequest;
import com.luis_jsx.bistro_360.dining.dto.OpeningHoursResponse;
import com.luis_jsx.bistro_360.dining.dto.OpeningHoursUpdateRequest;

import java.time.Clock;

@Service
public class OpeningHoursService {

	private final OpeningHoursRepository openingHoursRepository;
	private final AuditRecorder auditRecorder;
	private final Clock clock;

	public OpeningHoursService(OpeningHoursRepository openingHoursRepository, AuditRecorder auditRecorder,
			Clock clock) {
		this.openingHoursRepository = openingHoursRepository;
		this.auditRecorder = auditRecorder;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public List<OpeningHoursResponse> list(boolean includeDisabled) {
		List<OpeningHours> hours = includeDisabled
				? openingHoursRepository.findAllByOrderByDayOfWeekAscOpensAtAsc()
				: openingHoursRepository.findByActiveTrueOrderByDayOfWeekAscOpensAtAsc();
		return hours.stream().map(OpeningHoursMapper::toResponse).toList();
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public OpeningHoursResponse create(OpeningHoursCreateRequest request) {
		assertValidWindow(request.opensAt(), request.closesAt());
		OpeningHours hours = OpeningHours.create(request.dayOfWeek(), request.opensAt(), request.closesAt(),
				LocalDateTime.now(clock));
		assertNoActiveDuplicate(hours);
		try {
			OpeningHours saved = openingHoursRepository.saveAndFlush(hours);
			auditRecorder.record("OPENING_HOURS_CREATE", "OPENING_HOURS", String.valueOf(saved.getId()),
					saved.getVersion(), null);
			return OpeningHoursMapper.toResponse(saved);
		} catch (org.springframework.dao.DataIntegrityViolationException ex) {
			throw new OpeningHoursConflictException();
		}
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public OpeningHoursResponse update(Long id, OpeningHoursUpdateRequest request) {
		OpeningHours hours = openingHoursRepository.findById(id)
				.orElseThrow(OpeningHoursNotFoundException::new);
		if (request.version() != null && !request.version().equals(hours.getVersion())) {
			throw new OpeningHoursConflictException();
		}
		Integer dayOfWeek = request.dayOfWeek() != null ? request.dayOfWeek() : hours.getDayOfWeek();
		java.time.LocalTime opensAt = request.opensAt() != null ? request.opensAt() : hours.getOpensAt();
		java.time.LocalTime closesAt = request.closesAt() != null ? request.closesAt() : hours.getClosesAt();
		hours.replaceDetails(dayOfWeek, opensAt, closesAt, LocalDateTime.now(clock));
		assertValidWindow(opensAt, closesAt);
		if (request.active() != null) {
			if (request.active()) {
				hours.activate(LocalDateTime.now(clock));
			} else {
				hours.deactivate(LocalDateTime.now(clock));
			}
		}
		assertNoActiveDuplicate(hours);
		try {
			OpeningHours saved = openingHoursRepository.saveAndFlush(hours);
			auditRecorder.record("OPENING_HOURS_UPDATE", "OPENING_HOURS", String.valueOf(saved.getId()),
					saved.getVersion(), null);
			return OpeningHoursMapper.toResponse(saved);
		} catch (org.springframework.dao.DataIntegrityViolationException ex) {
			throw new OpeningHoursConflictException();
		}
	}

	@Transactional
	public void delete(Long id) {
		OpeningHours hours = openingHoursRepository.findById(id)
				.orElseThrow(OpeningHoursNotFoundException::new);
		if (!hours.isActive()) {
			return;
		}
		hours.deactivate(LocalDateTime.now(clock));
		OpeningHours saved = openingHoursRepository.saveAndFlush(hours);
		auditRecorder.record("OPENING_HOURS_DELETE", "OPENING_HOURS", String.valueOf(saved.getId()),
				saved.getVersion(), null);
	}

	private static void assertValidWindow(java.time.LocalTime opensAt, java.time.LocalTime closesAt) {
		if (opensAt.equals(closesAt)) {
			throw new OpeningHoursInvalidWindowException("closesAt",
					"opensAt and closesAt must not be identical");
		}
	}

	private void assertNoActiveDuplicate(OpeningHours target) {
		if (!target.isActive()) {
			return;
		}
		openingHoursRepository.findAllByOrderByDayOfWeekAscOpensAtAsc().stream()
				.filter(OpeningHours::isActive)
				.filter(other -> !other.getId().equals(target.getId()))
				.filter(other -> other.getDayOfWeek().equals(target.getDayOfWeek())
						&& other.getOpensAt().equals(target.getOpensAt()))
				.findFirst()
				.ifPresent(other -> {
					throw new OpeningHoursConflictException();
				});
	}
}
