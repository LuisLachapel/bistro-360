package com.luis_jsx.bistro_360.menu.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonDeserialize(using = DishCreateRequestDeserializer.class)
public record DishCreateRequest(
		@NotNull Long categoryId,
		@NotBlank @Size(max = 120) String name,
		@Size(max = 2000) String description,
		@NotNull
		@DecimalMin("0.00")
		@DecimalMax("99999999.99")
		@Digits(integer = 8, fraction = 2) BigDecimal price,
		@Size(max = 500)
		@Pattern(regexp = "^https?://\\S+$", message = "must be an absolute http or https URL") String imageUrl,
		Boolean available) {

	public DishCreateRequest {
		name = trim(name);
		description = isEmpty(description) ? null : description;
		imageUrl = trim(imageUrl);
		available = available == null ? Boolean.TRUE : available;
	}

	private static String trim(String value) {
		return value == null ? null : value.trim();
	}

	private static boolean isEmpty(String value) {
		return value == null || value.isBlank();
	}
}
