package com.luis_jsx.bistro_360.order.application;

public class OrderNotFoundException extends RuntimeException {

	public OrderNotFoundException() {
		super("Order does not exist");
	}
}
