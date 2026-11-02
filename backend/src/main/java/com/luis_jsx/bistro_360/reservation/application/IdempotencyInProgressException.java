package com.luis_jsx.bistro_360.reservation.application;

public class IdempotencyInProgressException extends RuntimeException {

	public IdempotencyInProgressException() {
		super("An identical request is still being processed");
	}
}
