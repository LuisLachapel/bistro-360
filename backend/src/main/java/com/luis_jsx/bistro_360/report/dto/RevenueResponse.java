package com.luis_jsx.bistro_360.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * Ventas y propinas por período. Ventas = SUM(subtotal + tax), propinas =
 * SUM(tip) separadas (la propina nunca infla el ingreso por ventas) y total
 * cobrado = SUM(total) (propina incluida). Importes como string decimal.
 */
public record RevenueResponse(
		@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate from,
		@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate to,
		String groupBy,
		String currency,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal salesTotal,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal tipsTotal,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal total,
		List<RevenueSeriesRow> series) {
}
