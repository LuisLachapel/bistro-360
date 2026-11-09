package com.luis_jsx.bistro_360.report.domain;

import java.time.LocalDate;

/** Conteos de reserva por período según los estados capturados al consultar. */
public record ReservationPeriodRow(
		LocalDate periodStart,
		long created,
		long noShow,
		long cancelled,
		long seated,
		long confirmed,
		long completed) {
}
