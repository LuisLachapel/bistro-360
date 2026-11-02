package com.luis_jsx.bistro_360.reservation.application;

public class ReservationVersionConflictException extends RuntimeException {

	public ReservationVersionConflictException() {
		super("The reservation was modified concurrently");
	}
}
