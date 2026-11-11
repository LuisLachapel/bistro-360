package com.luis_jsx.bistro_360.menu;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import com.luis_jsx.bistro_360.audit.application.AuditRecorder;
import com.luis_jsx.bistro_360.audit.application.CurrentActor;
import com.luis_jsx.bistro_360.menu.application.DishConflictException;
import com.luis_jsx.bistro_360.menu.application.DishMapper;
import com.luis_jsx.bistro_360.menu.application.DishNotFoundException;
import com.luis_jsx.bistro_360.menu.application.DishService;
import com.luis_jsx.bistro_360.menu.application.DishVersionConflictException;
import com.luis_jsx.bistro_360.menu.application.InvalidDishCategoryException;
import com.luis_jsx.bistro_360.menu.domain.Category;
import com.luis_jsx.bistro_360.menu.domain.CategoryRepository;
import com.luis_jsx.bistro_360.menu.domain.Dish;
import com.luis_jsx.bistro_360.menu.domain.DishRepository;
import com.luis_jsx.bistro_360.menu.dto.DishAvailabilityRequest;
import com.luis_jsx.bistro_360.menu.dto.DishCreateRequest;
import com.luis_jsx.bistro_360.menu.dto.DishUpdateRequest;

class DishServiceTest {

	private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-22T12:00:00Z"), ZoneOffset.UTC);

	private DishRepository dishRepository;
	private CategoryRepository categoryRepository;
	private Category category;
	private Dish dish;
	private DishService service;

	@BeforeEach
	void setUp() {
		dishRepository = mock(DishRepository.class);
		categoryRepository = mock(CategoryRepository.class);
		category = mock(Category.class);
		dish = mock(Dish.class);
		service = new DishService(dishRepository, categoryRepository, new DishMapper(), noopAuditRecorder(), CLOCK);
	}

	/** Los tests unitarios no auditan: recorder no-op. */
	private AuditRecorder noopAuditRecorder() {
		return new AuditRecorder(null, null, CLOCK) {
			@Override
			public void record(String action, String resourceType, String resourceId, Integer resourceVersion,
					String detail) {
			}

			@Override
			public void record(CurrentActor.Actor actor, String action, String resourceType, String resourceId,
					Integer resourceVersion, String detail) {
			}
		};
	}

	@Test
	void createTranslatesIntegrityViolationToDishConflict() {
		when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));
		when(dishRepository.saveAndFlush(any(Dish.class)))
				.thenThrow(new DataIntegrityViolationException("constraint detail"));

		assertThatThrownBy(() -> service.create(createRequest()))
				.isInstanceOf(DishConflictException.class)
				.hasMessageNotContaining("constraint detail");
	}

	@Test
	void createTranslatesOptimisticLockToDishVersionConflict() {
		when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));
		when(dishRepository.saveAndFlush(any(Dish.class)))
				.thenThrow(new ObjectOptimisticLockingFailureException(Dish.class, 1));

		assertThatThrownBy(() -> service.create(createRequest()))
				.isInstanceOf(DishVersionConflictException.class);
	}

	@Test
	void createRejectsUnknownCategory() {
		when(categoryRepository.findById(5L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.create(createRequest()))
				.isInstanceOf(InvalidDishCategoryException.class);
	}

	@Test
	void updateTranslatesIntegrityViolationToDishConflict() {
		when(dishRepository.findById(1L)).thenReturn(Optional.of(dish));
		when(dish.isDeleted()).thenReturn(false);
		when(dish.getVersion()).thenReturn(0);
		when(dish.getCategory()).thenReturn(category);
		when(category.getId()).thenReturn(5L);
		when(dish.getName()).thenReturn("Chicken");
		when(dish.getDescription()).thenReturn(null);
		when(dish.getPrice()).thenReturn(new BigDecimal("9.00"));
		when(dish.getImageUrl()).thenReturn(null);
		when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));
		when(dishRepository.saveAndFlush(dish))
				.thenThrow(new DataIntegrityViolationException("constraint detail"));

		assertThatThrownBy(() -> service.update(1L, updateRequest()))
				.isInstanceOf(DishConflictException.class)
				.hasMessageNotContaining("constraint detail");
	}

	@Test
	void updateRejectsDeletedDishAsNotFound() {
		when(dishRepository.findById(1L)).thenReturn(Optional.of(dish));
		when(dish.isDeleted()).thenReturn(true);

		assertThatThrownBy(() -> service.update(1L, updateRequest()))
				.isInstanceOf(DishNotFoundException.class);
	}

	@Test
	void updateRejectsStaleVersion() {
		when(dishRepository.findById(1L)).thenReturn(Optional.of(dish));
		when(dish.isDeleted()).thenReturn(false);
		when(dish.getVersion()).thenReturn(3);

		assertThatThrownBy(() -> service.update(1L, updateRequest()))
				.isInstanceOf(DishVersionConflictException.class);
	}

	@Test
	void changeAvailabilityTranslatesIntegrityViolationToDishConflict() {
		when(dishRepository.findById(1L)).thenReturn(Optional.of(dish));
		when(dish.isDeleted()).thenReturn(false);
		when(dish.getVersion()).thenReturn(0);
		when(dish.isAvailable()).thenReturn(true);
		when(dishRepository.saveAndFlush(dish))
				.thenThrow(new DataIntegrityViolationException("constraint detail"));

		assertThatThrownBy(() -> service.changeAvailability(1L, new DishAvailabilityRequest(false, 0)))
				.isInstanceOf(DishConflictException.class)
				.hasMessageNotContaining("constraint detail");
	}

	@Test
	void changeAvailabilityRejectsStaleVersion() {
		when(dishRepository.findById(1L)).thenReturn(Optional.of(dish));
		when(dish.isDeleted()).thenReturn(false);
		when(dish.getVersion()).thenReturn(2);

		assertThatThrownBy(() -> service.changeAvailability(1L, new DishAvailabilityRequest(false, 1)))
				.isInstanceOf(DishVersionConflictException.class);
	}

	@Test
	void deleteTranslatesOptimisticLockToDishVersionConflict() {
		when(dishRepository.findById(1L)).thenReturn(Optional.of(dish));
		when(dish.isDeleted()).thenReturn(false);
		when(dishRepository.saveAndFlush(dish))
				.thenThrow(new ObjectOptimisticLockingFailureException(Dish.class, 1));

		assertThatThrownBy(() -> service.delete(1L))
				.isInstanceOf(DishVersionConflictException.class);
	}

	@Test
	void deleteIsIdempotentForAlreadyDeletedDish() {
		when(dishRepository.findById(1L)).thenReturn(Optional.of(dish));
		when(dish.isDeleted()).thenReturn(true);

		service.delete(1L);

		org.mockito.Mockito.verify(dishRepository, org.mockito.Mockito.never()).saveAndFlush(any());
	}

	private static DishCreateRequest createRequest() {
		return new DishCreateRequest(5L, "Chicken", null, new BigDecimal("9.00"), null, true);
	}

	private static DishUpdateRequest updateRequest() {
		return new DishUpdateRequest(5L, "Pancakes", null, new BigDecimal("10.00"), null, 0);
	}
}
