package com.luis_jsx.bistro_360.dining.api;

import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.luis_jsx.bistro_360.common.dto.PageResponse;
import com.luis_jsx.bistro_360.dining.application.TableService;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;
import com.luis_jsx.bistro_360.dining.dto.TableCreateRequest;
import com.luis_jsx.bistro_360.dining.dto.TableResponse;
import com.luis_jsx.bistro_360.dining.dto.TableStatusRequest;
import com.luis_jsx.bistro_360.dining.dto.TableUpdateRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/tables")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin tables", description = "Administrative restaurant table lifecycle")
public class AdminTableController {

	private final TableService tableService;

	public AdminTableController(TableService tableService) {
		this.tableService = tableService;
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','HOST','WAITER')")
	@Operation(summary = "List tables (active ones by default)")
	public PageResponse<TableResponse> list(
			@PageableDefault(sort = "code", direction = Sort.Direction.ASC) Pageable pageable,
			@RequestParam(required = false) String zone,
			@RequestParam(required = false) RestaurantTable.Status status,
			@RequestParam(required = false, name = "capacityFrom") Integer capacityFrom,
			@RequestParam(required = false, name = "capacityTo") Integer capacityTo,
			@RequestParam(required = false, name = "includeDisabled") Boolean includeDisabled) {
		return tableService.list(pageable, zone, status, capacityFrom, capacityTo, includeDisabled);
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','HOST','WAITER')")
	@Operation(summary = "Show an active table")
	public TableResponse detail(@PathVariable Long id) {
		return tableService.get(id);
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
	@Operation(summary = "Create a table")
	public ResponseEntity<TableResponse> create(@Valid @RequestBody TableCreateRequest request) {
		TableResponse response = tableService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(response.id())
				.toUri();
		return ResponseEntity.created(location).body(response);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
	@Operation(summary = "Replace code, capacity and zone of a table")
	public TableResponse update(@PathVariable Long id, @Valid @RequestBody TableUpdateRequest request) {
		return tableService.update(id, request);
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','HOST')")
	@Operation(summary = "Toggle the operational status of a table")
	public TableResponse changeStatus(@PathVariable Long id, @Valid @RequestBody TableStatusRequest request) {
		return tableService.changeStatus(id, request);
	}

	@DeleteMapping("/{id}")
	@org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
	@Operation(summary = "Deactivate a table (logical delete)")
	public void delete(@PathVariable Long id) {
		tableService.delete(id);
	}
}
