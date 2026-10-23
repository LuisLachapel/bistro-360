package com.luis_jsx.bistro_360.auth.dto;

import java.util.List;
import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserCreateRequest(
		@NotBlank @Email @Size(max = 160) String email,
		@NotBlank @Size(max = 120) String fullName,
		@NotBlank @ValidPassword String password,
		@NotEmpty List<@NotBlank String> roles) {

	public UserCreateRequest {
		email = normalizeEmail(email);
		fullName = trimOrNull(fullName);
	}

	private static String normalizeEmail(String value) {
		return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
	}

	private static String trimOrNull(String value) {
		return value == null ? null : value.trim();
	}
}
