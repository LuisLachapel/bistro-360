package com.luis_jsx.bistro_360.config.settings.application;

public class SettingsConflictException extends RuntimeException {

	public SettingsConflictException() {
		super("Restaurant settings conflict");
	}
}
