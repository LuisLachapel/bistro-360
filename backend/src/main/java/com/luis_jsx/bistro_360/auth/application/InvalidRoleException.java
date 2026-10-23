package com.luis_jsx.bistro_360.auth.application;

public class InvalidRoleException extends RuntimeException {

	private final String field;

	public InvalidRoleException(String field) {
		super("Invalid role");
		this.field = field;
	}

	public String getField() {
		return field;
	}
}
