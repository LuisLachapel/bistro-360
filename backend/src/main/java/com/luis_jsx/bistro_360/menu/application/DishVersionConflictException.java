package com.luis_jsx.bistro_360.menu.application;

public class DishVersionConflictException extends RuntimeException {

	public DishVersionConflictException() {
		super("Dish version conflict");
	}
}
