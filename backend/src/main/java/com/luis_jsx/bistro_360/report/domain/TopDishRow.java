package com.luis_jsx.bistro_360.report.domain;

/**
 * Línea del top de platos: snapshot de `order_item` (sin join a `dish`),
 * de modo que un plato borrado lógicamente sigue contando.
 */
public record TopDishRow(
		Long dishId,
		String dishName,
		long soldQuantity) {
}
