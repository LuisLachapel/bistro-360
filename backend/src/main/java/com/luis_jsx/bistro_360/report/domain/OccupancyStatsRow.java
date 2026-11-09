package com.luis_jsx.bistro_360.report.domain;

import java.math.BigDecimal;

/**
 * Agregado de ocupaciones (ancla `seated_at` en zona operativa).
 * `averageSeconds` es la media de `released_at - seated_at` solo sobre
 * ocupaciones con `released_at` NOT NULL; `null` cuando no hay ninguna.
 */
public record OccupancyStatsRow(
		long occupancyCount,
		long uniqueTables,
		long reservationOccupancies,
		long walkInOccupancies,
		BigDecimal averageSeconds) {
}
