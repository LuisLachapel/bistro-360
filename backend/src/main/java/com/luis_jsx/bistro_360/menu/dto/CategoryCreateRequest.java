package com.luis_jsx.bistro_360.menu.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CategoryCreateRequest(
		@NotBlank @Size(max = 80) String name,
		@NotBlank @Size(max = 80)
		@Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "must be lowercase letters, digits and single hyphens") String slug,
		@Size(max = 255) String description,
		@Min(0) @Max(32767) Short displayOrder) {

	public CategoryCreateRequest {
		name = trimOrNull(name);
		slug = trimOrNull(slug);
	}

	private static String trimOrNull(String value) {
		return value == null ? null : value.trim();
	}
}
