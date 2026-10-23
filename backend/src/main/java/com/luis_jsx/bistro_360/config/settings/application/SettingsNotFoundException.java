package com.luis_jsx.bistro_360.config.settings.application;

public class SettingsNotFoundException extends RuntimeException {

	public SettingsNotFoundException() {
		super("Restaurant settings not found");
	}
}
