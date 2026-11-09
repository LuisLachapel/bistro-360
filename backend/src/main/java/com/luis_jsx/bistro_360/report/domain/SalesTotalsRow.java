package com.luis_jsx.bistro_360.report.domain;

/** Totales de ventas/propinas del rango tal como quedaron congelados en `orders`. */
public record SalesTotalsRow(
		java.math.BigDecimal salesTotal,
		java.math.BigDecimal tipsTotal,
		java.math.BigDecimal total,
		long orderCount) {
}
