package com.luis_jsx.bistro_360.dining.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;

public record OccupancySeatRequest(
		@NotNull Long reservationId,
		LocalDateTime expectedReleaseAt) {
}
