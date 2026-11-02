package com.luis_jsx.bistro_360.reservation.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CustomerResponse(
		Long id,
		String fullName,
		String email,
		String phone,
		Integer version,
		LocalDateTime createdAt,
		LocalDateTime updatedAt,
		Long reservationCount) {
}
