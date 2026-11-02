package com.luis_jsx.bistro_360.dining.dto;

import java.time.LocalDateTime;
import java.time.LocalTime;

public record OpeningHoursResponse(
		Long id,
		Integer dayOfWeek,
		LocalTime opensAt,
		LocalTime closesAt,
		Boolean crossesMidnight,
		Boolean active,
		Integer version) {
}
