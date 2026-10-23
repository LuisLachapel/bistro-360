package com.luis_jsx.bistro_360.menu.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.luis_jsx.bistro_360.menu.application.CategoryService;
import com.luis_jsx.bistro_360.menu.dto.CategoryResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/menu/categories")
@Tag(name = "Menu categories", description = "Public category catalog")
public class CategoryController {

	private final CategoryService categoryService;

	public CategoryController(CategoryService categoryService) {
		this.categoryService = categoryService;
	}

	@GetMapping
	@Operation(summary = "List active categories")
	public List<CategoryResponse> list() {
		return categoryService.listPublic();
	}
}
