package com.luis_jsx.bistro_360.report.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonFormat;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * Elemento de la serie de ventas. `period` es la etiqueta del según `groupBy`
 * (`2026-10-01` para DAY/WEEK ISO, `2026-10` para MONTH); cuando el período no
 * tuvo ventas llega con `"0.00"` (la serie nunca pierde períodos).
 */
public record RevenueSeriesRow(
		String period,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal sales,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal tips,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal total) {
}
