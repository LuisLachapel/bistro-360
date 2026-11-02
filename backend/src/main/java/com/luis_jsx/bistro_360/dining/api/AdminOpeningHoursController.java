package com.luis_jsx.bistro_360.dining.api;

import java.net.URI;
import java.util.List;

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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.luis_jsx.bistro_360.dining.application.OpeningHoursService;
import com.luis_jsx.bistro_360.dining.dto.OpeningHoursCreateRequest;
import com.luis_jsx.bistro_360.dining.dto.OpeningHoursResponse;
import com.luis_jsx.bistro_360.dining.dto.OpeningHoursUpdateRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/opening-hours")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Opening hours", description = "Operating hours with midnight-crossing support")
public class AdminOpeningHoursController {

	private final OpeningHoursService openingHoursService;

	public AdminOpeningHoursController(OpeningHoursService openingHoursService) {
		this.openingHoursService = openingHoursService;
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','HOST')")
	@Operation(summary = "List operating-hour windows")
	public List<OpeningHoursResponse> list(
			@RequestParam(required = false, name = "includeDisabled") Boolean includeDisabled) {
		return openingHoursService.list(Boolean.TRUE.equals(includeDisabled));
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Create an operating-hour window")
	public ResponseEntity<OpeningHoursResponse> create(@Valid @RequestBody OpeningHoursCreateRequest request) {
		OpeningHoursResponse response = openingHoursService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(response.id())
				.toUri();
		return ResponseEntity.created(location).body(response);
	}

	@PatchMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Partially edit an operating-hour window")
	public OpeningHoursResponse update(@PathVariable Long id,
			@Valid @RequestBody OpeningHoursUpdateRequest request) {
		return openingHoursService.update(id, request);
	}

	@DeleteMapping("/{id}")
	@org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Deactivate an operating-hour window (idempotent)")
	public void delete(@PathVariable Long id) {
		openingHoursService.delete(id);
	}
}
