package com.luis_jsx.bistro_360.dining.dto;

import java.time.LocalTime;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record OpeningHoursUpdateRequest(
		@Min(1) @Max(7) Integer dayOfWeek,
		LocalTime opensAt,
		LocalTime closesAt,
		Boolean active,
		Integer version) {
}
