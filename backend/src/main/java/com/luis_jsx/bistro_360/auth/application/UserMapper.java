package com.luis_jsx.bistro_360.auth.application;

import org.springframework.stereotype.Component;

import com.luis_jsx.bistro_360.auth.domain.User;
import com.luis_jsx.bistro_360.auth.dto.MeResponse;
import com.luis_jsx.bistro_360.auth.dto.UserResponse;
import com.luis_jsx.bistro_360.auth.dto.UserSummaryResponse;

@Component
public class UserMapper {

	public UserResponse toResponse(User user) {
		UserSnapshot snapshot = UserSnapshot.from(user);
		return new UserResponse(
				snapshot.id(),
				snapshot.email(),
				snapshot.fullName(),
				user.isEnabled(),
				snapshot.roles(),
				user.getLastLoginAt(),
				user.getVersion());
	}

	public UserSummaryResponse toSummary(UserSnapshot user) {
		return new UserSummaryResponse(user.id(), user.email(), user.fullName(), user.roles());
	}

	public MeResponse toMe(UserSnapshot user) {
		return new MeResponse(user.id(), user.email(), user.fullName(), user.roles());
	}
}
