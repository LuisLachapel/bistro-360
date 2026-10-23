package com.luis_jsx.bistro_360.auth.api;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import com.luis_jsx.bistro_360.auth.application.RoleService;
import com.luis_jsx.bistro_360.auth.dto.RoleResponse;
import com.luis_jsx.bistro_360.common.error.ProblemDetailsFactory;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/v1/admin/roles")
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin roles", description = "Fixed role catalog")
public class AdminRoleController {

	private final RoleService roleService;
	private final ProblemDetailsFactory problems;

	public AdminRoleController(RoleService roleService, ProblemDetailsFactory problems) {
		this.roleService = roleService;
		this.problems = problems;
	}

	@GetMapping
	@Operation(summary = "List roles")
	public List<RoleResponse> list() {
		return roleService.list();
	}

	@RequestMapping(path = "/{id}", method = { RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH,
			RequestMethod.DELETE })
	@Operation(summary = "Roles cannot be mutated")
	public ResponseEntity<ProblemDetail> mutate(@PathVariable Long id, HttpServletRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED",
				"Method not allowed", URI.create(request.getRequestURI()));
		return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
				.contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.body(problem);
	}
}
