package com.luis_jsx.bistro_360.report.api;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.luis_jsx.bistro_360.report.application.ReportService;
import com.luis_jsx.bistro_360.report.dto.OccupancyResponse;
import com.luis_jsx.bistro_360.report.dto.ReservationsReportResponse;
import com.luis_jsx.bistro_360.report.dto.RevenueResponse;
import com.luis_jsx.bistro_360.report.dto.SummaryResponse;
import com.luis_jsx.bistro_360.report.dto.TopDishesResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Reportes de solo lectura (Fase 6). Controlador delgado: solo endpoints,
 * conversión tipada de parámetros y delegación; la whitelist de `groupBy` y
 * el límite `limit` se validan en `ReportService` (design §7-§8). Sin
 * `Pageable`: las series no paginan.
 */
@RestController
@RequestMapping("/api/v1/admin/reports")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Reports", description = "Read-only reports: top dishes, revenue, summary, occupancy, reservations")
public class ReportController {

	private final ReportService reportService;

	public ReportController(ReportService reportService) {
		this.reportService = reportService;
	}

	@GetMapping("/top-dishes")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
	@Operation(summary = "Top selling dishes from closed orders (snapshot of order_item)")
	public TopDishesResponse topDishes(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(defaultValue = "DAY") String groupBy,
			@RequestParam(defaultValue = "10") Integer limit) {
		return reportService.topDishes(from, to, groupBy, limit);
	}

	@GetMapping("/revenue")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
	@Operation(summary = "Sales and tips per period (tips are reported separately)")
	public RevenueResponse revenue(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(defaultValue = "DAY") String groupBy) {
		return reportService.revenue(from, to, groupBy);
	}

	@GetMapping("/summary")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
	@Operation(summary = "Period summary: sales, tips, average ticket and reservations")
	public SummaryResponse summary(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(defaultValue = "DAY") String groupBy) {
		return reportService.summary(from, to, groupBy);
	}

	@GetMapping("/occupancy")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
	@Operation(summary = "Occupancy by seated_at with the restaurant timezone")
	public OccupancyResponse occupancy(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(defaultValue = "DAY") String groupBy) {
		return reportService.occupancy(from, to, groupBy);
	}

	@GetMapping("/reservations")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
	@Operation(summary = "Reservation state census per reservation_date")
	public ReservationsReportResponse reservations(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(defaultValue = "DAY") String groupBy) {
		return reportService.reservations(from, to, groupBy);
	}
}
