package com.luis_jsx.bistro_360.menu.api;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.luis_jsx.bistro_360.common.dto.PageResponse;
import com.luis_jsx.bistro_360.menu.application.DishService;
import com.luis_jsx.bistro_360.menu.dto.DishResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/menu/dishes")
@Tag(name = "Menu dishes", description = "Public dish catalog")
public class DishController {

	private final DishService dishService;

	public DishController(DishService dishService) {
		this.dishService = dishService;
	}

	@GetMapping
	@Operation(summary = "List available dishes")
	public PageResponse<DishResponse> list(
			@PageableDefault(page = 0, size = 10) Pageable pageable,
			@RequestParam(required = false) Long categoryId,
			@RequestParam(required = false) String q) {
		return dishService.listPublic(categoryId, q, pageable);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Show a publicly visible dish")
	public DishResponse detail(@PathVariable Long id) {
		return dishService.getPublic(id);
	}
}
