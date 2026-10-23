package com.luis_jsx.bistro_360.auth.application;

public class UserEmailTakenException extends RuntimeException {

	public UserEmailTakenException() {
		super("Email is already registered");
	}
}
