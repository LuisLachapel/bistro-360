package com.luis_jsx.bistro_360.reservation.api;

import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.luis_jsx.bistro_360.common.dto.PageResponse;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfigRepository;
import com.luis_jsx.bistro_360.reservation.application.ReservationService;
import com.luis_jsx.bistro_360.reservation.domain.Reservation;
import com.luis_jsx.bistro_360.reservation.dto.ReservationCreateRequest;
import com.luis_jsx.bistro_360.reservation.dto.ReservationResponse;
import com.luis_jsx.bistro_360.reservation.dto.ReservationStatusUpdateRequest;
import com.luis_jsx.bistro_360.reservation.dto.ReservationUpdateRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/reservations")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin reservations", description = "Reservation management for staff")
public class AdminReservationController {

	private final ReservationService reservationService;
	private final RestaurantConfigRepository configRepository;
	private final Clock clock;

	public AdminReservationController(ReservationService reservationService,
			RestaurantConfigRepository configRepository, Clock clock) {
		this.reservationService = reservationService;
		this.configRepository = configRepository;
		this.clock = clock;
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','HOST','WAITER')")
	@Operation(summary = "List reservations (WAITER sees only the current day)")
	public PageResponse<ReservationResponse> list(
			@PageableDefault(size = 20, sort = { "date", "startTime" }, direction = Sort.Direction.ASC) Pageable pageable,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam(required = false) Reservation.Status status,
			@RequestParam(required = false) Long tableId,
			@RequestParam(required = false) Long customerId) {
		if (isWaiterOnly() && date == null) {
			date = today();
		}
		return reservationService.list(date, status, tableId, customerId, pageable);
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','HOST','WAITER')")
	@Operation(summary = "Show a reservation with customer and tables")
	public ReservationResponse detail(@PathVariable Long id) {
		return reservationService.get(id);
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','HOST')")
	@Operation(summary = "Create a reservation manually (no hold, born CONFIRMED)")
	public ResponseEntity<ReservationResponse> createManual(@Valid @RequestBody ReservationCreateRequest request) {
		ReservationResponse response = reservationService.createManual(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(response.id())
				.toUri();
		return ResponseEntity.created(location).body(response);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','HOST')")
	@Operation(summary = "Replace date, party size and notes; slots are recomputed")
	public ReservationResponse update(@PathVariable Long id,
			@Valid @RequestBody ReservationUpdateRequest request) {
		return reservationService.update(id, request);
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','HOST')")
	@Operation(summary = "Administrative state transition")
	public ReservationResponse changeStatus(@PathVariable Long id,
			@Valid @RequestBody ReservationStatusUpdateRequest request) {
		return reservationService.changeStatus(id, request);
	}

	/** Decisión 4: WAITER (sin otro rol) solo consulta reservas del día. */
	private boolean isWaiterOnly() {
		var authorities = SecurityContextHolder.getContext().getAuthentication().getAuthorities();
		boolean higher = authorities.stream().anyMatch(granted -> {
			String authority = granted.getAuthority();
			return authority.equals("ROLE_ADMIN") || authority.equals("ROLE_MANAGER")
					|| authority.equals("ROLE_HOST");
		});
		boolean waiter = authorities.stream().anyMatch(granted -> granted.getAuthority().equals("ROLE_WAITER"));
		return waiter && !higher;
	}

	private LocalDate today() {
		var config = configRepository.findAll().iterator().next();
		return LocalDate.now(clock.withZone(ZoneId.of(config.getTimezone())));
	}
}
