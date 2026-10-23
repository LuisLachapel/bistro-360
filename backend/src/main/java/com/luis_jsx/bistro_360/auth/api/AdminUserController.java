package com.luis_jsx.bistro_360.auth.api;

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

import com.luis_jsx.bistro_360.auth.application.UserService;
import com.luis_jsx.bistro_360.auth.dto.UserCreateRequest;
import com.luis_jsx.bistro_360.auth.dto.UserResponse;
import com.luis_jsx.bistro_360.auth.dto.UserRolesUpdateRequest;
import com.luis_jsx.bistro_360.auth.dto.UserUpdateRequest;
import com.luis_jsx.bistro_360.common.dto.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin users", description = "Administrative user management")
public class AdminUserController {

	private final UserService userService;

	public AdminUserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping
	@Operation(summary = "List users")
	public PageResponse<UserResponse> list(
			@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable,
			@RequestParam(required = false) String q,
			@RequestParam(required = false) Boolean enabled,
			@RequestParam(required = false) String role) {
		return userService.list(pageable, q, enabled, role);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Get a user")
	public UserResponse get(@PathVariable Long id) {
		return userService.get(id);
	}

	@PostMapping
	@Operation(summary = "Create a user")
	public ResponseEntity<UserResponse> create(@Valid @RequestBody UserCreateRequest request) {
		UserResponse response = userService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(response.id())
				.toUri();
		return ResponseEntity.created(location).body(response);
	}

	@PatchMapping("/{id}")
	@Operation(summary = "Update a user partially")
	public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
		return userService.update(id, request);
	}

	@PutMapping("/{id}/roles")
	@Operation(summary = "Replace a user's roles")
	public UserResponse replaceRoles(@PathVariable Long id, @Valid @RequestBody UserRolesUpdateRequest request) {
		return userService.replaceRoles(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Deactivate a user")
	public void deactivate(@PathVariable Long id) {
		userService.update(id, new UserUpdateRequest(null, false, null, null));
	}
}
