package com.luis_jsx.bistro_360.order.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderCancelRequest(
		@NotBlank @Size(max = 255) String cancelReason) {
}
