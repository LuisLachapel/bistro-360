package com.luis_jsx.bistro_360.config.settings.api;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.luis_jsx.bistro_360.config.settings.application.SettingsService;
import com.luis_jsx.bistro_360.config.settings.dto.RestaurantSettingsResponse;
import com.luis_jsx.bistro_360.config.settings.dto.RestaurantSettingsUpdateRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/settings")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin settings", description = "Restaurant global configuration")
public class SettingsController {

	private final SettingsService settingsService;

	public SettingsController(SettingsService settingsService) {
		this.settingsService = settingsService;
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
	@Operation(summary = "Get the restaurant settings")
	public RestaurantSettingsResponse get() {
		return settingsService.get();
	}

	@PutMapping
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Replace the restaurant settings")
	public RestaurantSettingsResponse update(@Valid @RequestBody RestaurantSettingsUpdateRequest request) {
		return settingsService.update(request);
	}
}
