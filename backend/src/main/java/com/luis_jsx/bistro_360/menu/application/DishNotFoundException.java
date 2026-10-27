package com.luis_jsx.bistro_360.menu.application;

public class DishNotFoundException extends RuntimeException {

	public DishNotFoundException() {
		super("Dish not found");
	}
}
