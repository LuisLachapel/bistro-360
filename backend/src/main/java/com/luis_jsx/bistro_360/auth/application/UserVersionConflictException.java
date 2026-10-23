package com.luis_jsx.bistro_360.auth.application;

public class UserVersionConflictException extends RuntimeException {

	public UserVersionConflictException() {
		super("User version conflict");
	}
}
