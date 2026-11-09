package com.luis_jsx.bistro_360.report.dto;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * Ocupación del rango (ancla `seated_at` en zona operativa).
 * `averageDurationMinutes` es la media entera en minutos de
 * `released_at - seated_at` solo sobre ocupaciones cerradas (`null` cuando no
 * hay ninguna); las activas cuentan en los totales. La rotación de mesas no
 * es un campo obligatorio: el cliente puede derivarla de
 * `occupancyCount / uniqueTablesUsed`.
 */
public record OccupancyResponse(
		@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate from,
		@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate to,
		Long occupancyCount,
		Long uniqueTablesUsed,
		Long reservationOccupancies,
		Long walkInOccupancies,
		Integer averageDurationMinutes) {
}
