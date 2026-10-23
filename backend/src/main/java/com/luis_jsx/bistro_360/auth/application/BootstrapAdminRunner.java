package com.luis_jsx.bistro_360.auth.application;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class BootstrapAdminRunner implements ApplicationRunner {

	private final BootstrapAdminService bootstrapAdminService;

	public BootstrapAdminRunner(BootstrapAdminService bootstrapAdminService) {
		this.bootstrapAdminService = bootstrapAdminService;
	}

	@Override
	public void run(ApplicationArguments args) {
		bootstrapAdminService.ensureAdmin();
	}
}
