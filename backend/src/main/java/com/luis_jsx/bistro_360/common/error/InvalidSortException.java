package com.luis_jsx.bistro_360.common.error;

public class InvalidSortException extends RuntimeException {

	public InvalidSortException(String message) {
		super(message);
	}

	public InvalidSortException(String message, Throwable cause) {
		super(message, cause);
	}
}
