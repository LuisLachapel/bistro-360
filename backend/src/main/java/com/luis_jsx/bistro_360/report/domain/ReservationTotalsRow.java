package com.luis_jsx.bistro_360.report.domain;

/** Contadores de reserva del rango para el resumen (ancla `reservation_date`). */
public record ReservationTotalsRow(
		long created,
		long noShow,
		long cancelled,
		long completed) {
}
