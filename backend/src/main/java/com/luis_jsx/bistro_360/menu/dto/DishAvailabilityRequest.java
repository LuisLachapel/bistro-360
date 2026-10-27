package com.luis_jsx.bistro_360.menu.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record DishAvailabilityRequest(
		@NotNull Boolean available,
		@PositiveOrZero Integer version) {
}
