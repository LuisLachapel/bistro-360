package com.luis_jsx.bistro_360.report.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Fila de ventas agregadas por período (solo los períodos con pedidos). */
public record RevenuePeriodRow(
		LocalDate periodStart,
		BigDecimal sales,
		BigDecimal tips,
		BigDecimal total,
		long orderCount) {
}
