package com.luis_jsx.bistro_360.config.settings.dto;

import java.time.ZoneId;
import java.util.Set;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TimezoneValidator implements ConstraintValidator<ValidTimezone, String> {

	private static final Set<String> ZONE_IDS = ZoneId.getAvailableZoneIds();

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null || value.isBlank()) {
			return true;
		}
		return "UTC".equals(value) || ZONE_IDS.contains(value);
	}
}
