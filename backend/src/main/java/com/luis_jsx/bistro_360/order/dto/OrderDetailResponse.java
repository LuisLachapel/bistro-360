package com.luis_jsx.bistro_360.order.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonFormat;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderDetailResponse(
		Long id,
		String channel,
		String status,
		Long reservationId,
		Long tableId,
		Long customerId,
		@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDateTime openedAt,
		@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDateTime closedAt,
		@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate businessDate,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal subtotal,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal tax,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal tip,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal total,
		Integer version,
		List<OrderItemResponse> items) {
}
