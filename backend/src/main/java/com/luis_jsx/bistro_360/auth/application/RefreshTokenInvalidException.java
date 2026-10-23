package com.luis_jsx.bistro_360.auth.application;

public class RefreshTokenInvalidException extends RuntimeException {

	public RefreshTokenInvalidException() {
		super("Refresh token is invalid");
	}
}
