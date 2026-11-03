package com.luis_jsx.bistro_360.order.application;

public class OrderItemNotFoundException extends RuntimeException {

	public OrderItemNotFoundException() {
		super("Order item does not exist");
	}
}
