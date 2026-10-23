package com.luis_jsx.bistro_360.common.error;

public class InvalidPageSizeException extends RuntimeException {

	private final String value;

	public InvalidPageSizeException(String value) {
		super("Invalid page size: " + value);
		this.value = value;
	}

	public String getValue() {
		return value;
	}
}
