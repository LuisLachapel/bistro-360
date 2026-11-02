package com.luis_jsx.bistro_360.reservation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ReservationStatusUpdateRequest(
		@NotBlank @Pattern(regexp = "PENDING|CONFIRMED|SEATED|COMPLETED|CANCELLED|NO_SHOW") String status,
		Integer version) {
}
