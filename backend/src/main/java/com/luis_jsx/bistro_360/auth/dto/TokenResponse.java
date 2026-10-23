package com.luis_jsx.bistro_360.auth.dto;

public record TokenResponse(
		String accessToken,
		String tokenType,
		long expiresIn,
		String refreshToken,
		UserSummaryResponse user) {

	public static TokenResponse bearer(String accessToken, long expiresIn, String refreshToken,
			UserSummaryResponse user) {
		return new TokenResponse(accessToken, "Bearer", expiresIn, refreshToken, user);
	}
}
