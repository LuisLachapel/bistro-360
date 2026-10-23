package com.luis_jsx.bistro_360.auth.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

public record UserRolesUpdateRequest(
		@NotEmpty List<@NotBlank String> roles,
		Integer version) {
}
