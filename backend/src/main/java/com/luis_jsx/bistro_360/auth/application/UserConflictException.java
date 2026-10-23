package com.luis_jsx.bistro_360.auth.application;

public class UserConflictException extends RuntimeException {

	public UserConflictException() {
		super("User conflicts with existing data");
	}
}
