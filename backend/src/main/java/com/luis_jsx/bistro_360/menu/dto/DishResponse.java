package com.luis_jsx.bistro_360.menu.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonFormat;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

public record DishResponse(
		Long id,
		Long categoryId,
		String name,
		String description,
		@JsonSerialize(using = ToStringSerializer.class) BigDecimal price,
		String imageUrl,
		boolean available,
		int version,
		@JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt,
		@JsonFormat(shape = JsonFormat.Shape.STRING) Instant updatedAt,
		@JsonFormat(shape = JsonFormat.Shape.STRING) Instant deletedAt) {
}
