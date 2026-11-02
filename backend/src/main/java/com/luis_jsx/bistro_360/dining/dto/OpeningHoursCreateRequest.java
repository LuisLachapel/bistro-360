package com.luis_jsx.bistro_360.dining.dto;

import java.time.LocalTime;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record OpeningHoursCreateRequest(
		@NotNull @Min(1) @Max(7) Integer dayOfWeek,
		@NotNull LocalTime opensAt,
		@NotNull LocalTime closesAt) {
}
