package com.luis_jsx.bistro_360.auth.dto;

import java.nio.charset.StandardCharsets;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordValidator implements ConstraintValidator<ValidPassword, String> {

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		return value.length() >= 8
				&& value.length() <= 72
				&& value.getBytes(StandardCharsets.UTF_8).length <= 72;
	}
}
