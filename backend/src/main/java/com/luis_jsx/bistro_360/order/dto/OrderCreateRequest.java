package com.luis_jsx.bistro_360.order.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import com.luis_jsx.bistro_360.order.domain.Order.Channel;

import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderCreateRequest(
		@NotNull Channel channel,
		Long reservationId,
		Long customerId,
		Long tableId) {
}
