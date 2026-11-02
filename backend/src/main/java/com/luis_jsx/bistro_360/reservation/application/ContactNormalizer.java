package com.luis_jsx.bistro_360.reservation.application;

import java.util.Locale;

/**
 * Normaliza email (minúsculas + trim) y teléfono (E.164) según los specs de
 * `customers`. Un teléfono claramente inválido lanza {@link InvalidContactException}.
 */
public final class ContactNormalizer {

	private ContactNormalizer() {
	}

	public static String normalizeEmail(String raw) {
		if (raw == null) {
			return null;
		}
		String trimmed = raw.trim();
		return trimmed.isEmpty() ? null : trimmed.toLowerCase(Locale.ROOT);
	}

	public static String normalizePhone(String raw) {
		if (raw == null) {
			return null;
		}
		String condensed = raw.replaceAll("[\\s\\-.()]", "");
		if (condensed.isEmpty()) {
			return null;
		}
		String digits;
		if (condensed.startsWith("+")) {
			digits = condensed.substring(1);
		} else {
			digits = condensed;
		}
		if (!digits.matches("[0-9]+")) {
			throw new InvalidContactException("phone");
		}
		if (condensed.startsWith("+")) {
			if (digits.length() < 8 || digits.length() > 15) {
				throw new InvalidContactException("phone");
			}
			return "+" + digits;
		}
		// Sin prefijo: un número local de 10 dígitos se asume NANP (+1).
		if (digits.length() == 10) {
			return "+1" + digits;
		}
		if (digits.length() < 8 || digits.length() > 15) {
			throw new InvalidContactException("phone");
		}
		return "+" + digits;
	}
}
