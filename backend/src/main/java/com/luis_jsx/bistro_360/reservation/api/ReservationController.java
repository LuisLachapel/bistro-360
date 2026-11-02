package com.luis_jsx.bistro_360.reservation.api;

import java.net.URI;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.luis_jsx.bistro_360.reservation.application.MissingIdempotencyKeyException;
import com.luis_jsx.bistro_360.reservation.application.ReservationService;
import com.luis_jsx.bistro_360.reservation.dto.ReservationCancelRequest;
import com.luis_jsx.bistro_360.reservation.dto.ReservationCreateRequest;
import com.luis_jsx.bistro_360.reservation.dto.ReservationLookupRequest;
import com.luis_jsx.bistro_360.reservation.dto.ReservationResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/reservations")
@Tag(name = "Reservations", description = "Public reservation lifecycle: creation with idempotency, lookup and cancel")
public class ReservationController {

	private final ReservationService reservationService;

	public ReservationController(ReservationService reservationService) {
		this.reservationService = reservationService;
	}

	@PostMapping
	@Operation(summary = "Create a public reservation (requires Idempotency-Key header)")
	public ResponseEntity<?> create(
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
			@Valid @RequestBody ReservationCreateRequest request) {
		if (idempotencyKey == null || idempotencyKey.isBlank()) {
			throw new MissingIdempotencyKeyException();
		}
		ReservationService.CreationResult result = reservationService.createPublic(request, idempotencyKey.trim());
		if (result.replay()) {
			return ResponseEntity.status(result.replayStatus())
					.contentType(MediaType.APPLICATION_JSON)
					.body(result.replayBody());
		}
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
				.path("/api/v1/reservations/{code}")
				.buildAndExpand(result.response().code())
				.toUri();
		return ResponseEntity.created(location).body(result.response());
	}

	@PostMapping("/lookup")
	@Operation(summary = "Look up a reservation by code and own contact")
	public ReservationResponse lookup(@Valid @RequestBody ReservationLookupRequest request) {
		return reservationService.lookup(request.code(), request.email(), request.phone());
	}

	@PostMapping("/{code}/cancel")
	@Operation(summary = "Cancel a reservation by code and own contact")
	public ReservationResponse cancel(@PathVariable String code,
			@Valid @RequestBody ReservationCancelRequest request) {
		return reservationService.cancelPublic(code, request);
	}
}
