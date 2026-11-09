package com.luis_jsx.bistro_360.report.dto;

import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * Top de platos vendidos sobre pedidos `CLOSED` (snapshot de `order_item`).
 * `items` va ordenado por `soldQuantity` descendente con `dishId` de desempate.
 */
public record TopDishesResponse(
		@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate from,
		@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate to,
		String groupBy,
		Integer limit,
		String currency,
		List<TopDishItem> items) {
}
