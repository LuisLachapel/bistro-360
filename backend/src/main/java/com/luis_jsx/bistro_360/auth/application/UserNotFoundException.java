package com.luis_jsx.bistro_360.auth.application;

public class UserNotFoundException extends RuntimeException {

	public UserNotFoundException() {
		super("User not found");
	}
}
