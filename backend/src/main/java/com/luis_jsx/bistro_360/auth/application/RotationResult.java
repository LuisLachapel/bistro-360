package com.luis_jsx.bistro_360.auth.application;

public record RotationResult(Status status, String refreshToken, UserSnapshot user) {

	public enum Status {
		ROTATED,
		REUSED,
		INVALID
	}

	public static RotationResult rotated(String refreshToken, UserSnapshot user) {
		return new RotationResult(Status.ROTATED, refreshToken, user);
	}

	public static RotationResult reused() {
		return new RotationResult(Status.REUSED, null, null);
	}

	public static RotationResult invalid() {
		return new RotationResult(Status.INVALID, null, null);
	}
}
