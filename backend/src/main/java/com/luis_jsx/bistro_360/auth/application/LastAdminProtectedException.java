package com.luis_jsx.bistro_360.auth.application;

public class LastAdminProtectedException extends RuntimeException {

	public LastAdminProtectedException() {
		super("At least one active administrator is required");
	}
}
