package com.luis_jsx.bistro_360.reservation.dto;

import jakarta.validation.constraints.Size;

public record ReservationCancelRequest(
		@Size(max = 160) String email,
		@Size(max = 30) String phone) {
}
