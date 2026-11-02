package com.luis_jsx.bistro_360.reservation.dto;

import java.time.LocalDate;
import java.util.List;

public record AvailabilityResponse(
		LocalDate date,
		Integer partySize,
		List<AvailabilitySlot> slots) {
}
