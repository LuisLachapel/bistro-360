package com.luis_jsx.bistro_360.config.settings.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonDeserialize(using = RestaurantSettingsUpdateRequestDeserializer.class)
public record RestaurantSettingsUpdateRequest(
		@NotBlank @Size(max = 50) @ValidTimezone String timezone,
		@NotBlank @ValidCurrency String currency,
		@NotNull @Positive @Max(32767) Integer slotMinutes,
		@NotNull @Positive @Max(32767) Integer mealDurationMinutes,
		@NotNull @Positive @Max(32767) Integer reservationHoldMinutes,
		@NotNull @PositiveOrZero @Max(32767) Integer cancellationWindowHours,
		@NotNull
		@DecimalMin("0.0000")
		@DecimalMax("1.0000")
		@Digits(integer = 1, fraction = 4) BigDecimal taxRate,
		@NotNull
		@DecimalMin("0.0000")
		@DecimalMax("1.0000")
		@Digits(integer = 1, fraction = 4) BigDecimal tipRate,
		@NotNull @PositiveOrZero Integer version) {
}
