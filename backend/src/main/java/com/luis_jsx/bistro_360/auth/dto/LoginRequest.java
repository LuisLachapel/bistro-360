package com.luis_jsx.bistro_360.auth.dto;

import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LoginRequest(
		@NotBlank @Email @Size(max = 160) String email,
		@NotBlank @Size(max = 72) String password) {

	public LoginRequest {
		email = normalize(email);
	}

	private static String normalize(String value) {
		return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
	}
}
