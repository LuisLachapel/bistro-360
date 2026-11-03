package com.luis_jsx.bistro_360.order.application;

public class OrderAlreadyOpenException extends RuntimeException {

	public OrderAlreadyOpenException() {
		super("The table already has an open order");
	}
}
