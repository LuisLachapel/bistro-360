package com.luis_jsx.bistro_360.reservation.api;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.luis_jsx.bistro_360.reservation.application.AvailabilityService;
import com.luis_jsx.bistro_360.reservation.dto.AvailabilityResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Availability", description = "Public availability query (no auth)")
public class AvailabilityController {

	private final AvailabilityService availabilityService;

	public AvailabilityController(AvailabilityService availabilityService) {
		this.availabilityService = availabilityService;
	}

	@GetMapping("/availability")
	@Operation(summary = "Available slots for a date and party size")
	public AvailabilityResponse availability(
			@RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam("partySize") @Min(1) Integer partySize) {
		return availabilityService.availability(date, partySize);
	}
}
