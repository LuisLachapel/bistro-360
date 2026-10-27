package com.luis_jsx.bistro_360.menu.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.springframework.stereotype.Component;

import com.luis_jsx.bistro_360.menu.domain.Category;
import com.luis_jsx.bistro_360.menu.domain.Dish;
import com.luis_jsx.bistro_360.menu.dto.DishCreateRequest;
import com.luis_jsx.bistro_360.menu.dto.DishResponse;
import com.luis_jsx.bistro_360.menu.dto.DishUpdateRequest;

@Component
public class DishMapper {

	public Dish toEntity(DishCreateRequest request, Category category, LocalDateTime now) {
		return Dish.create(category, request.name(), request.description(), request.price(),
				request.imageUrl(), request.available(), now);
	}

	public void replaceDetails(Dish dish, DishUpdateRequest request, Category category) {
		dish.replaceDetails(category, request.name(), request.description(), request.price(),
				request.imageUrl());
	}

	public DishResponse toResponse(Dish dish) {
		return new DishResponse(
				dish.getId(),
				dish.getCategory().getId(),
				dish.getName(),
				dish.getDescription(),
				twoDecimals(dish.getPrice()),
				dish.getImageUrl(),
				dish.isAvailable(),
				dish.getVersion(),
				dish.getCreatedAt().toInstant(ZoneOffset.UTC),
				dish.getUpdatedAt().toInstant(ZoneOffset.UTC),
				dish.getDeletedAt() == null ? null : dish.getDeletedAt().toInstant(ZoneOffset.UTC));
	}

	private static BigDecimal twoDecimals(BigDecimal price) {
		return price.setScale(2, RoundingMode.UNNECESSARY);
	}
}
