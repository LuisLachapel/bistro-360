package com.luis_jsx.bistro_360.config.settings.application;

public class SettingsVersionConflictException extends RuntimeException {

	public SettingsVersionConflictException() {
		super("Restaurant settings version conflict");
	}
}
