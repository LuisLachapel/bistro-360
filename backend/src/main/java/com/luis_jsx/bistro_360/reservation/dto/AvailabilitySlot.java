package com.luis_jsx.bistro_360.reservation.dto;

import java.time.LocalTime;
import java.util.List;

public record AvailabilitySlot(
		LocalTime startTime,
		Boolean available,
		List<Long> tableIds) {
}
