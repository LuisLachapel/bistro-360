package com.luis_jsx.bistro_360.menu.api;

import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.luis_jsx.bistro_360.common.dto.PageResponse;
import com.luis_jsx.bistro_360.menu.application.CategoryService;
import com.luis_jsx.bistro_360.menu.dto.CategoryCreateRequest;
import com.luis_jsx.bistro_360.menu.dto.CategoryResponse;
import com.luis_jsx.bistro_360.menu.dto.CategoryUpdateRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/categories")
@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin categories", description = "Administrative category lifecycle")
public class AdminCategoryController {

	private final CategoryService categoryService;

	public AdminCategoryController(CategoryService categoryService) {
		this.categoryService = categoryService;
	}

	@GetMapping
	@Operation(summary = "List categories including inactive ones")
	public PageResponse<CategoryResponse> list(
			@PageableDefault(sort = "displayOrder", direction = Sort.Direction.ASC) Pageable pageable,
			@RequestParam(required = false) Boolean active) {
		return categoryService.listAdmin(pageable, active);
	}

	@PostMapping
	@Operation(summary = "Create a category")
	public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CategoryCreateRequest request) {
		CategoryResponse response = categoryService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(response.id())
				.toUri();
		return ResponseEntity.created(location).body(response);
	}

	@PatchMapping("/{id}")
	@Operation(summary = "Update a category partially")
	public CategoryResponse update(@PathVariable Long id, @Valid @RequestBody CategoryUpdateRequest request) {
		return categoryService.update(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Deactivate a category")
	public void deactivate(@PathVariable Long id) {
		categoryService.deactivate(id);
	}
}
