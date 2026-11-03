package com.luis_jsx.bistro_360.order.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderItemCreateRequest(
		@NotNull Long dishId,
		@NotNull @Min(1) Integer quantity,
		@Size(max = 255) String notes) {
}
