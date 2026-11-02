package com.luis_jsx.bistro_360.dining.application;

/**
 * Ventana de horario inválida: apertura y cierre idénticos no es un tramo
 * operativo ni un cruce de medianoche. Se responde como `VALIDATION_ERROR` (400).
 */
public class OpeningHoursInvalidWindowException extends RuntimeException {

	private final String field;

	public OpeningHoursInvalidWindowException(String field, String message) {
		super(message);
		this.field = field;
	}

	public String getField() {
		return field;
	}
}
