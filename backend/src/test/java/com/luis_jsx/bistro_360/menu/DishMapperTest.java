package com.luis_jsx.bistro_360.menu;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.luis_jsx.bistro_360.menu.application.DishMapper;
import com.luis_jsx.bistro_360.menu.domain.Category;
import com.luis_jsx.bistro_360.menu.domain.Dish;

import org.springframework.test.util.ReflectionTestUtils;

class DishMapperTest {

	private final DishMapper mapper = new DishMapper();

	@Test
	void responseNormalizesPriceToTwoDecimals() {
		LocalDateTime now = LocalDateTime.parse("2026-10-26T12:00:00");
		Category category = Category.create("Food", "food", null, (short) 1);
		ReflectionTestUtils.setField(category, "id", 3L);
		Dish dish = Dish.create(category, "Food", null,
				new BigDecimal("12.5"), null, true, now);

		var response = mapper.toResponse(dish);

		assertThat(response.price()).hasToString("12.50");
		assertThat(response.categoryId()).isEqualTo(3);
		assertThat(response.createdAt()).isEqualTo(now.toInstant(java.time.ZoneOffset.UTC));
		assertThat(response.updatedAt()).isEqualTo(now.toInstant(java.time.ZoneOffset.UTC));
	}

	@Test
	void responseMapsDeletedAtAsInstant() {
		LocalDateTime now = LocalDateTime.parse("2026-10-26T12:00:00");
		Dish dish = Dish.create(Category.create("Food", "food", null, (short) 1), "Food", null,
				new BigDecimal("12.5"), null, true, now);
		dish.markDeleted(now.plusMinutes(5));

		var response = mapper.toResponse(dish);

		assertThat(response.deletedAt()).isEqualTo(now.plusMinutes(5).toInstant(java.time.ZoneOffset.UTC));
		assertThat(response.available()).isFalse();
	}
}
