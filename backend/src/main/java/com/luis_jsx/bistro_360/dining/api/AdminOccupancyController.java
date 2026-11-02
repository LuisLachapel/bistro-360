package com.luis_jsx.bistro_360.dining.api;

import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.luis_jsx.bistro_360.dining.application.OccupancyService;
import com.luis_jsx.bistro_360.dining.dto.OccupancyReleaseRequest;
import com.luis_jsx.bistro_360.dining.dto.OccupancySeatRequest;
import com.luis_jsx.bistro_360.dining.dto.TableOccupancyListResponse;
import com.luis_jsx.bistro_360.dining.dto.TableOccupancyResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Table occupancy", description = "Active occupancy per table: seat, release and transfer")
public class AdminOccupancyController {

	private final OccupancyService occupancyService;

	public AdminOccupancyController(OccupancyService occupancyService) {
		this.occupancyService = occupancyService;
	}

	@GetMapping("/tables/{id}/occupancy")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','HOST','WAITER')")
	@Operation(summary = "Active occupancy and recent history of a table")
	public TableOccupancyListResponse list(@PathVariable Long id,
			@PageableDefault(sort = "seatedAt", direction = Sort.Direction.DESC) Pageable pageable) {
		return occupancyService.listOccupancy(id, pageable);
	}

	@PostMapping("/tables/{id}/occupancy")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','HOST')")
	@Operation(summary = "Seat a reservation at a table (walk-in arrives with orders)")
	public ResponseEntity<TableOccupancyResponse> seat(@PathVariable Long id,
			@Valid @RequestBody OccupancySeatRequest request) {
		TableOccupancyResponse response = occupancyService.seat(id, request);
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
				.path("/api/v1/admin/occupancy/{id}")
				.buildAndExpand(response.id())
				.toUri();
		return ResponseEntity.created(location).body(response);
	}

	@PatchMapping("/occupancy/{id}/release")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','HOST')")
	@Operation(summary = "Release an active occupancy, optionally transferring it to another table")
	public TableOccupancyResponse release(@PathVariable Long id,
			@RequestBody(required = false) OccupancyReleaseRequest request) {
		return occupancyService.release(id, request);
	}
}
