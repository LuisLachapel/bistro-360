package com.luis_jsx.bistro_360.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * Elemento de la serie de reservas. `confirmed` son los estados aún activos
 * (`PENDING` + `CONFIRMED`); `seated` cuenta `SEATED` + `COMPLETED`.
 */
public record ReservationsSeriesRow(
		String period,
		Long created,
		Long noShow,
		Long cancelled,
		Long seated,
		Long confirmed,
		Long completed) {
}
