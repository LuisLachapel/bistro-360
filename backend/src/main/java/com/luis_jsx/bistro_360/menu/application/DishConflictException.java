package com.luis_jsx.bistro_360.menu.application;

public class DishConflictException extends RuntimeException {

	public DishConflictException() {
		super("Dish conflicts with existing data");
	}
}
