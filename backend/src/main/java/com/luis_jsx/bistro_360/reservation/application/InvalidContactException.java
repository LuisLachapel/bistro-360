package com.luis_jsx.bistro_360.reservation.application;

public class InvalidContactException extends RuntimeException {

	private final String field;

	public InvalidContactException(String field) {
		this.field = field;
	}

	public String getField() {
		return field;
	}
}
