package com.luis_jsx.bistro_360.menu;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.luis_jsx.bistro_360.menu.domain.Category;

class CategoryTest {

	@Test
	void createAppliesDefaults() {
		Category category = Category.create("Food", "food", null, null);

		assertThat(category.getDisplayOrder()).isZero();
		assertThat(category.isActive()).isTrue();
		assertThat(category.getVersion()).isZero();
		assertThat(category.getDescription()).isNull();
	}

	@Test
	void domainMethodsMutateState() {
		Category category = Category.create("Food", "food", "Original", (short) 1);

		category.rename("Drinks");
		category.changeSlug("drinks");
		category.changeDescription("Updated");
		category.changeDisplayOrder((short) 9);
		category.deactivate();

		assertThat(category.getName()).isEqualTo("Drinks");
		assertThat(category.getSlug()).isEqualTo("drinks");
		assertThat(category.getDescription()).isEqualTo("Updated");
		assertThat(category.getDisplayOrder()).isEqualTo((short) 9);
		assertThat(category.isActive()).isFalse();
	}

	@Test
	void createDoesNotTrimItsArguments() {
		Category category = Category.create(" Food ", " food ", "  desc  ", (short) 2);

		assertThat(category.getName()).isEqualTo(" Food ");
		assertThat(category.getSlug()).isEqualTo(" food ");
		assertThat(category.getDescription()).isEqualTo("  desc  ");
	}
}
