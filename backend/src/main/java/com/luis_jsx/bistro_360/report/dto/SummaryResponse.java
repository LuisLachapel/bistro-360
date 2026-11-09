package com.luis_jsx.bistro_360.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonFormat;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * Resumen del período. `averageTicket` es el ticket promedio del importe
 * cobrado `SUM(total) / totalOrders` — propina incluida — con 2 decimales
 * (`"0.00"` cuando no hay pedidos, sin dividir por cero). Las reservas no
 * generan ventas ni propinas.
 */
public record SummaryResponse(
		@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate from,
		@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate to,
		String currency,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal salesTotal,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal tipsTotal,
		Long totalOrders,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal averageTicket,
		Long reservationsCreated,
		Long noShowCount,
		Long cancelledCount,
		Long completedReservations) {
}
