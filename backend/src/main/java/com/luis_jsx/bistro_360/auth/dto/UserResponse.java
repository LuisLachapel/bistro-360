package com.luis_jsx.bistro_360.auth.dto;

import java.time.LocalDateTime;
import java.util.List;

public record UserResponse(
		Long id,
		String email,
		String fullName,
		boolean enabled,
		List<String> roles,
		LocalDateTime lastLoginAt,
		Integer version) {
}
