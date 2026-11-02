package com.luis_jsx.bistro_360.dining.dto;

import java.time.LocalDateTime;

public record TableResponse(
		Long id,
		String code,
		Integer capacity,
		String zone,
		String status,
		Boolean active,
		Long currentOccupancyId,
		Long currentReservationId,
		Long currentOrderId,
		Integer version) {
}
