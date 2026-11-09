package com.luis_jsx.bistro_360.report.dto;

/** Línea del top de platos (snapshot de `order_item`; la cantidad es entera). */
public record TopDishItem(
		Long dishId,
		String dishName,
		Integer soldQuantity) {
}
