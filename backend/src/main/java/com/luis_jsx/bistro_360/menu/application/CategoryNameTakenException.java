package com.luis_jsx.bistro_360.menu.application;

public class CategoryNameTakenException extends RuntimeException {

	public CategoryNameTakenException() {
		super("Category name is already in use");
	}
}
