package com.luis_jsx.bistro_360.auth.application;

public class RefreshTokenReusedException extends RuntimeException {

	public RefreshTokenReusedException() {
		super("Refresh token was reused");
	}
}
