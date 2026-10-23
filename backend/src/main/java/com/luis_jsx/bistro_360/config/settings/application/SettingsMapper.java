package com.luis_jsx.bistro_360.config.settings.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneOffset;

import org.springframework.stereotype.Component;

import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfig;
import com.luis_jsx.bistro_360.config.settings.dto.RestaurantSettingsResponse;

@Component
public class SettingsMapper {

	public RestaurantSettingsResponse toResponse(RestaurantConfig config) {
		return new RestaurantSettingsResponse(
				config.getId(),
				config.getTimezone(),
				config.getCurrency(),
				config.getSlotMinutes(),
				config.getMealDurationMinutes(),
				config.getReservationHoldMinutes(),
				config.getCancellationWindowHours(),
				fourDecimals(config.getTaxRate()),
				fourDecimals(config.getTipRate()),
				config.getVersion(),
				config.getUpdatedAt().toInstant(ZoneOffset.UTC));
	}

	private static BigDecimal fourDecimals(BigDecimal value) {
		return value.setScale(4, RoundingMode.UNNECESSARY);
	}
}
