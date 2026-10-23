package com.luis_jsx.bistro_360.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserUpdateRequest(
		@Size(min = 1, max = 120) String fullName,
		Boolean enabled,
		@ValidPassword String password,
		Integer version) {

	public UserUpdateRequest {
		fullName = trimOrNull(fullName);
	}

	private static String trimOrNull(String value) {
		return value == null ? null : value.trim();
	}
}
