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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.luis_jsx.bistro_360.common.dto.PageResponse;
import com.luis_jsx.bistro_360.menu.application.DishService;
import com.luis_jsx.bistro_360.menu.dto.DishAvailabilityRequest;
import com.luis_jsx.bistro_360.menu.dto.DishCreateRequest;
import com.luis_jsx.bistro_360.menu.dto.DishResponse;
import com.luis_jsx.bistro_360.menu.dto.DishUpdateRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/dishes")
@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin dishes", description = "Administrative dish lifecycle")
public class AdminDishController {

	private final DishService dishService;

	public AdminDishController(DishService dishService) {
		this.dishService = dishService;
	}

	@GetMapping
	@Operation(summary = "List dishes including deleted ones on request")
	public PageResponse<DishResponse> list(
			@PageableDefault(sort = "name", direction = Sort.Direction.ASC) Pageable pageable,
			@RequestParam(required = false) Long categoryId,
			@RequestParam(required = false) String q,
			@RequestParam(required = false) Boolean available,
			@RequestParam(required = false) Boolean includeDeleted) {
		return dishService.listAdmin(pageable, categoryId, q, available, includeDeleted);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Show a dish, including deleted ones")
	public DishResponse detail(@PathVariable Long id) {
		return dishService.getAdmin(id);
	}

	@PostMapping
	@Operation(summary = "Create a dish")
	public ResponseEntity<DishResponse> create(@Valid @RequestBody DishCreateRequest request) {
		DishResponse response = dishService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(response.id())
				.toUri();
		return ResponseEntity.created(location).body(response);
	}

	@PutMapping("/{id}")
	@Operation(summary = "Replace the editable contents of a dish")
	public DishResponse update(@PathVariable Long id, @Valid @RequestBody DishUpdateRequest request) {
		return dishService.update(id, request);
	}

	@PatchMapping("/{id}/availability")
	@Operation(summary = "Change dish availability")
	public DishResponse changeAvailability(@PathVariable Long id,
			@Valid @RequestBody DishAvailabilityRequest request) {
		return dishService.changeAvailability(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Delete a dish logically")
	public void delete(@PathVariable Long id) {
		dishService.delete(id);
	}
}
