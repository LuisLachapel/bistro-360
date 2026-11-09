package com.luis_jsx.bistro_360.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * Inventario de reservas del rango. `noShowRate` = noShow / total entre 0 y 1
 * con 4 decimales (`"0.0000"` cuando no hay reservas, sin dividir por cero);
 * HALF_UP en el redondeo.
 */
public record ReservationsReportResponse(
		@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate from,
		@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate to,
		String groupBy,
		List<ReservationsSeriesRow> series,
		Long total,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal noShowRate) {
}
