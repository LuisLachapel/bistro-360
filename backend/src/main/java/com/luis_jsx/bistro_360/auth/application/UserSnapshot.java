package com.luis_jsx.bistro_360.auth.application;

import java.util.Comparator;
import java.util.List;

import com.luis_jsx.bistro_360.auth.domain.User;

public record UserSnapshot(Long id, String email, String fullName, List<String> roles) {

	public static UserSnapshot from(User user) {
		List<String> roles = user.getRoles().stream()
				.map(role -> role.getCode())
				.sorted(Comparator.naturalOrder())
				.toList();
		return new UserSnapshot(user.getId(), user.getEmail(), user.getFullName(), roles);
	}
}
