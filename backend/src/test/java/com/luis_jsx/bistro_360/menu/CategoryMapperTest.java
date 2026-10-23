package com.luis_jsx.bistro_360.menu;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.luis_jsx.bistro_360.menu.application.CategoryMapper;
import com.luis_jsx.bistro_360.menu.domain.Category;
import com.luis_jsx.bistro_360.menu.dto.CategoryCreateRequest;
import com.luis_jsx.bistro_360.menu.dto.CategoryResponse;

class CategoryMapperTest {

	private final CategoryMapper mapper = new CategoryMapper();

	@Test
	void mapsCreateRequestToEntityWithNormalizedValuesAndDefaults() {
		CategoryCreateRequest request = new CategoryCreateRequest("  Food  ", " food ", "  ", null);

		Category category = mapper.toEntity(request, null, request.displayOrder());

		assertThat(category.getName()).isEqualTo("Food");
		assertThat(category.getSlug()).isEqualTo("food");
		assertThat(category.getDescription()).isNull();
		assertThat(category.getDisplayOrder()).isZero();
		assertThat(category.isActive()).isTrue();
		assertThat(category.getVersion()).isZero();
	}

	@Test
	void mapsEntityToResponsePreservingNullDescriptionAndVersion() {
		Category category = Category.create("Food", "food", null, (short) 3);

		CategoryResponse response = mapper.toResponse(category);

		assertThat(response.id()).isNull();
		assertThat(response.name()).isEqualTo("Food");
		assertThat(response.slug()).isEqualTo("food");
		assertThat(response.description()).isNull();
		assertThat(response.displayOrder()).isEqualTo((short) 3);
		assertThat(response.active()).isTrue();
		assertThat(response.version()).isZero();
	}
}
