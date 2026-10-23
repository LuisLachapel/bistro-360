package com.luis_jsx.bistro_360.menu.application;

import org.springframework.stereotype.Component;

import com.luis_jsx.bistro_360.menu.domain.Category;
import com.luis_jsx.bistro_360.menu.dto.CategoryCreateRequest;
import com.luis_jsx.bistro_360.menu.dto.CategoryResponse;

@Component
public class CategoryMapper {

	public Category toEntity(CategoryCreateRequest request, String description, Short displayOrder) {
		return Category.create(request.name(), request.slug(), description, displayOrder);
	}

	public CategoryResponse toResponse(Category category) {
		return new CategoryResponse(
				category.getId(),
				category.getName(),
				category.getSlug(),
				category.getDescription(),
				category.getDisplayOrder(),
				category.isActive(),
				category.getVersion());
	}
}
