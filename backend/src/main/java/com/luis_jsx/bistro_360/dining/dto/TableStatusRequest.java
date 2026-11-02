package com.luis_jsx.bistro_360.dining.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record TableStatusRequest(
		@NotBlank @Pattern(regexp = "AVAILABLE|OUT_OF_SERVICE") String status,
		Integer version) {
}
