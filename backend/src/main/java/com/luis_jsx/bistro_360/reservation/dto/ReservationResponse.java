package com.luis_jsx.bistro_360.reservation.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public record ReservationResponse(
		Long id,
		String code,
		LocalDate date,
		LocalTime startTime,
		LocalTime endTime,
		Boolean crossesMidnight,
		Integer partySize,
		String status,
		String notes,
		LocalDateTime holdExpiresAt,
		LocalDateTime cancelledAt,
		LocalDateTime createdAt,
		LocalDateTime updatedAt,
		Integer version,
		ReservationCustomerView customer,
		List<ReservationTableResponse> tables) {
}
