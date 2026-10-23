package com.luis_jsx.bistro_360.config.settings.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonFormat;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

public record RestaurantSettingsResponse(
		Byte id,
		String timezone,
		String currency,
		short slotMinutes,
		short mealDurationMinutes,
		short reservationHoldMinutes,
		short cancellationWindowHours,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal taxRate,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal tipRate,
		int version,
		@JsonFormat(shape = JsonFormat.Shape.STRING) Instant updatedAt) {
}
