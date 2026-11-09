package com.luis_jsx.bistro_360.report.application;

/**
 * Validación de rango/parámetros de reportes (rango invertido, groupBy fuera
 * de la whitelist, limit fuera de 1..100): se responde 400 VALIDATION_ERROR
 * con el campo implicado. Sin códigos de error nuevos (design §7).
 */
public class ReportInvalidRequestException extends RuntimeException {

	private final String field;

	public ReportInvalidRequestException(String field, String message) {
		super(message);
		this.field = field;
	}

	public String getField() {
		return field;
	}
}
