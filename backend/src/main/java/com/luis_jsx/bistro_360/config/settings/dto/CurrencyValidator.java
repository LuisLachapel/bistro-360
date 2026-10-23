package com.luis_jsx.bistro_360.config.settings.dto;

import java.util.Currency;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CurrencyValidator implements ConstraintValidator<ValidCurrency, String> {

	private static final Set<String> CURRENCY_CODES = Currency.getAvailableCurrencies().stream()
			.map(Currency::getCurrencyCode)
			.filter(code -> !"XXX".equals(code) && !"XTS".equals(code))
			.collect(Collectors.toUnmodifiableSet());

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null || value.isBlank()) {
			return true;
		}
		String normalized = value.trim().toUpperCase(Locale.ROOT);
		return normalized.length() == 3 && CURRENCY_CODES.contains(normalized);
	}
}
