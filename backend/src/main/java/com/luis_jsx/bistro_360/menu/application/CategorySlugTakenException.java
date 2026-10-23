package com.luis_jsx.bistro_360.menu.application;

public class CategorySlugTakenException extends RuntimeException {

	public CategorySlugTakenException() {
		super("Category slug is already in use");
	}
}
