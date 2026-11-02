package com.luis_jsx.bistro_360.dining.dto;

import java.time.LocalDateTime;

public record TableOccupancyResponse(
		Long id,
		Long tableId,
		Long reservationId,
		Long orderId,
		LocalDateTime seatedAt,
		LocalDateTime expectedReleaseAt,
		LocalDateTime releasedAt) {
}
