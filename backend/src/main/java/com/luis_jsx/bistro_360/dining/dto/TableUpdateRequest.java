package com.luis_jsx.bistro_360.dining.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TableUpdateRequest(
		@NotBlank @Size(min = 1, max = 20) String code,
		@NotNull @Min(1) @Max(20) Integer capacity,
		@Size(max = 40) String zone,
		Integer version) {
}
