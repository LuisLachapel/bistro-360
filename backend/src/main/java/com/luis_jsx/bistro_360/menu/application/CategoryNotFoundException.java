package com.luis_jsx.bistro_360.menu.application;

public class CategoryNotFoundException extends RuntimeException {

	public CategoryNotFoundException() {
		super("Category not found");
	}
}
