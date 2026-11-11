package com.luis_jsx.bistro_360.menu.application;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.audit.application.AuditRecorder;
import com.luis_jsx.bistro_360.common.dto.PageResponse;
import com.luis_jsx.bistro_360.common.error.InvalidSortException;
import com.luis_jsx.bistro_360.menu.domain.Category;
import com.luis_jsx.bistro_360.menu.domain.CategoryRepository;
import com.luis_jsx.bistro_360.menu.domain.Dish;
import com.luis_jsx.bistro_360.menu.domain.DishRepository;
import com.luis_jsx.bistro_360.menu.dto.DishAvailabilityRequest;
import com.luis_jsx.bistro_360.menu.dto.DishCreateRequest;
import com.luis_jsx.bistro_360.menu.dto.DishResponse;
import com.luis_jsx.bistro_360.menu.dto.DishUpdateRequest;

import java.time.Clock;
import java.math.BigDecimal;

@Service
public class DishService {

	private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "name", "price", "available", "createdAt",
			"updatedAt");

	private final DishRepository dishRepository;
	private final CategoryRepository categoryRepository;
	private final DishMapper dishMapper;
	private final AuditRecorder auditRecorder;
	private final Clock clock;

	public DishService(DishRepository dishRepository, CategoryRepository categoryRepository, DishMapper dishMapper,
			AuditRecorder auditRecorder, Clock clock) {
		this.dishRepository = dishRepository;
		this.categoryRepository = categoryRepository;
		this.dishMapper = dishMapper;
		this.auditRecorder = auditRecorder;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public PageResponse<DishResponse> listPublic(Long categoryId, String q, Pageable pageable) {
		Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
				Sort.by(Sort.Direction.ASC, "name", "id"));
		Page<Dish> page = dishRepository.searchPublic(categoryId, queryPattern(q), sorted);
		return PageResponse.from(page.map(dishMapper::toResponse));
	}

	@Transactional(readOnly = true)
	public DishResponse getPublic(Long id) {
		return dishMapper.toResponse(dishRepository.findPublicById(id).orElseThrow(DishNotFoundException::new));
	}

	@Transactional(readOnly = true)
	public PageResponse<DishResponse> listAdmin(Pageable pageable, Long categoryId, String q, Boolean available,
			Boolean includeDeleted) {
		Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), adminSort(pageable));
		Page<Dish> page = dishRepository.searchAdmin(categoryId, queryPattern(q), available,
				Boolean.TRUE.equals(includeDeleted), sorted);
		return PageResponse.from(page.map(dishMapper::toResponse));
	}

	@Transactional(readOnly = true)
	public DishResponse getAdmin(Long id) {
		return dishMapper.toResponse(dishRepository.findById(id).orElseThrow(DishNotFoundException::new));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public DishResponse create(DishCreateRequest request) {
		Category category = categoryRepository.findById(request.categoryId())
				.orElseThrow(InvalidDishCategoryException::new);
		Dish dish = dishMapper.toEntity(request, category, LocalDateTime.now(clock));
		try {
			Dish saved = dishRepository.saveAndFlush(dish);
			auditRecorder.record("DISH_CREATE", "DISH", String.valueOf(saved.getId()), saved.getVersion(), null);
			return dishMapper.toResponse(saved);
		} catch (OptimisticLockingFailureException ex) {
			throw new DishVersionConflictException();
		} catch (DataIntegrityViolationException ex) {
			throw new DishConflictException();
		}
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public DishResponse update(Long id, DishUpdateRequest request) {
		Dish dish = dishRepository.findById(id).orElseThrow(DishNotFoundException::new);
		if (dish.isDeleted()) {
			throw new DishNotFoundException();
		}
		if (request.version() != null && !request.version().equals(dish.getVersion())) {
			throw new DishVersionConflictException();
		}

		boolean changed = false;
		BigDecimal newPrice = request.price();
		if (!Objects.equals(request.categoryId(), dish.getCategory().getId())
				|| !dish.getName().equals(request.name())
				|| !Objects.equals(request.description(), dish.getDescription())
				|| !newPrice.equals(dish.getPrice())
				|| !Objects.equals(request.imageUrl(), dish.getImageUrl())) {
			Category category = categoryRepository.findById(request.categoryId())
					.orElseThrow(InvalidDishCategoryException::new);
			dishMapper.replaceDetails(dish, request, category);
			dish.touch(LocalDateTime.now(clock));
			changed = true;
		}

		if (!changed) {
			return dishMapper.toResponse(dish);
		}
		try {
			Dish saved = dishRepository.saveAndFlush(dish);
			auditRecorder.record("DISH_UPDATE", "DISH", String.valueOf(saved.getId()), saved.getVersion(), null);
			return dishMapper.toResponse(saved);
		} catch (OptimisticLockingFailureException ex) {
			throw new DishVersionConflictException();
		} catch (DataIntegrityViolationException ex) {
			throw new DishConflictException();
		}
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public DishResponse changeAvailability(Long id, DishAvailabilityRequest request) {
		Dish dish = dishRepository.findById(id).orElseThrow(DishNotFoundException::new);
		if (dish.isDeleted()) {
			throw new DishNotFoundException();
		}
		if (request.version() != null && !request.version().equals(dish.getVersion())) {
			throw new DishVersionConflictException();
		}
		if (request.available().equals(dish.isAvailable())) {
			return dishMapper.toResponse(dish);
		}
		dish.changeAvailability(request.available());
		dish.touch(LocalDateTime.now(clock));
		try {
			Dish saved = dishRepository.saveAndFlush(dish);
			auditRecorder.record("DISH_AVAILABILITY", "DISH", String.valueOf(saved.getId()), saved.getVersion(),
					"available=" + saved.isAvailable());
			return dishMapper.toResponse(saved);
		} catch (OptimisticLockingFailureException ex) {
			throw new DishVersionConflictException();
		} catch (DataIntegrityViolationException ex) {
			throw new DishConflictException();
		}
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void delete(Long id) {
		Dish dish = dishRepository.findById(id).orElseThrow(DishNotFoundException::new);
		if (dish.isDeleted()) {
			return;
		}
		dish.markDeleted(LocalDateTime.now(clock));
		dish.touch(LocalDateTime.now(clock));
		try {
			Dish saved = dishRepository.saveAndFlush(dish);
			auditRecorder.record("DISH_DELETE", "DISH", String.valueOf(saved.getId()), saved.getVersion(), null);
		} catch (OptimisticLockingFailureException ex) {
			throw new DishVersionConflictException();
		} catch (DataIntegrityViolationException ex) {
			throw new DishConflictException();
		}
	}

	private static Sort adminSort(Pageable pageable) {
		Sort sort = pageable.getSort();
		for (Sort.Order order : sort) {
			if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
				throw new InvalidSortException("Invalid sort field");
			}
		}
		if (sort.isEmpty()) {
			sort = Sort.by(Sort.Direction.ASC, "name");
		}
		if (sort.getOrderFor("id") != null) {
			return sort;
		}
		return sort.and(Sort.by(Sort.Direction.ASC, "id"));
	}

	private static String queryPattern(String q) {
		if (q == null || q.isBlank()) {
			return null;
		}
		String escaped = q.trim()
				.replace("\\", "\\\\")
				.replace("%", "\\%")
				.replace("_", "\\_");
		return "%" + escaped.toLowerCase(Locale.ROOT) + "%";
	}
}
