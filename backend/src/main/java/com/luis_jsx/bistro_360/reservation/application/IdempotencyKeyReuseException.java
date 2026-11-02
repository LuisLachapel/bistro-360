package com.luis_jsx.bistro_360.reservation.application;

public class IdempotencyKeyReuseException extends RuntimeException {

	public IdempotencyKeyReuseException() {
		super("Idempotency key was already used with a different payload");
	}
}
