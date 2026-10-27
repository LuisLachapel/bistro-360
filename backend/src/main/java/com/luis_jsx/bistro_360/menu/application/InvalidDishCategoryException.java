package com.luis_jsx.bistro_360.menu.application;

public class InvalidDishCategoryException extends RuntimeException {

	public String getField() {
		return "categoryId";
	}
}
