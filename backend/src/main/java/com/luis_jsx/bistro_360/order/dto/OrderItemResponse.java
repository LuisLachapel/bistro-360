package com.luis_jsx.bistro_360.order.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderItemResponse(
		Long id,
		Long dishId,
		String dishName,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal unitPrice,
		Integer quantity,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal lineTotal,
		String notes) {
}
