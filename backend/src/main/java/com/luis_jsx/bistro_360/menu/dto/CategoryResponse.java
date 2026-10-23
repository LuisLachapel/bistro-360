package com.luis_jsx.bistro_360.menu.dto;

public record CategoryResponse(
		Long id,
		String name,
		String slug,
		String description,
		short displayOrder,
		boolean active,
		Integer version) {
}
