package com.luis_jsx.bistro_360.menu.application;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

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
import com.luis_jsx.bistro_360.menu.dto.CategoryCreateRequest;
import com.luis_jsx.bistro_360.menu.dto.CategoryResponse;
import com.luis_jsx.bistro_360.menu.dto.CategoryUpdateRequest;

import jakarta.validation.ConstraintViolationException;

@Service
public class CategoryService {

	private static final Pattern SLUG_PATTERN = Pattern.compile("^[a-z0-9]+(?:-[a-z0-9]+)*$");
	private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("displayOrder", "name", "id");

	private final CategoryRepository categoryRepository;
	private final CategoryMapper categoryMapper;
	private final AuditRecorder auditRecorder;

	public CategoryService(CategoryRepository categoryRepository, CategoryMapper categoryMapper,
			AuditRecorder auditRecorder) {
		this.categoryRepository = categoryRepository;
		this.categoryMapper = categoryMapper;
		this.auditRecorder = auditRecorder;
	}

	@Transactional(readOnly = true)
	public List<CategoryResponse> listPublic() {
		return categoryRepository.findByActiveTrueOrderByDisplayOrderAscNameAscIdAsc().stream()
				.map(categoryMapper::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public PageResponse<CategoryResponse> listAdmin(Pageable pageable, Boolean active) {
		validateSort(pageable.getSort());
		Pageable effectivePageable = withIdTieBreaker(pageable);
		Page<Category> page = active == null
				? categoryRepository.findAll(effectivePageable)
				: categoryRepository.findAllByActive(active, effectivePageable);
		return PageResponse.from(page.map(categoryMapper::toResponse));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public CategoryResponse create(CategoryCreateRequest request) {
		String name = requireText(request.name(), "name");
		String slug = requireSlug(request.slug());
		if (categoryRepository.existsActiveNameWithCollation(name)) {
			throw new CategoryNameTakenException();
		}
		if (categoryRepository.existsActiveSlugWithCollation(slug)) {
			throw new CategorySlugTakenException();
		}
		Category category = categoryMapper.toEntity(request, normalizeDescription(request.description()),
				request.displayOrder());
		Category saved = categoryRepository.saveAndFlush(category);
		auditRecorder.record("CATEGORY_CREATE", "CATEGORY", String.valueOf(saved.getId()), saved.getVersion(), null);
		return categoryMapper.toResponse(saved);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public CategoryResponse update(Long id, CategoryUpdateRequest request) {
		Category category = categoryRepository.findById(id).orElseThrow(CategoryNotFoundException::new);
		if (request.version() != null && !request.version().equals(category.getVersion())) {
			throw new CategoryVersionConflictException();
		}

		boolean changed = false;

		if (request.name() != null) {
			String name = requireText(request.name(), "name");
			if (!name.equals(category.getName())) {
				if (category.isActive() && categoryRepository.existsActiveNameWithCollationAndIdNot(name, id)) {
					throw new CategoryNameTakenException();
				}
				category.rename(name);
				changed = true;
			}
		}

		if (request.slug() != null) {
			String slug = requireSlug(request.slug());
			if (!slug.equals(category.getSlug())) {
				if (category.isActive() && categoryRepository.existsActiveSlugWithCollationAndIdNot(slug, id)) {
					throw new CategorySlugTakenException();
				}
				category.changeSlug(slug);
				changed = true;
			}
		}

		if (request.description() != null) {
			String description = normalizeDescription(request.description());
			if (!Objects.equals(description, category.getDescription())) {
				category.changeDescription(description);
				changed = true;
			}
		}

		if (request.displayOrder() != null && request.displayOrder() != category.getDisplayOrder()) {
			category.changeDisplayOrder(request.displayOrder());
			changed = true;
		}

		if (!changed) {
			return categoryMapper.toResponse(category);
		}
		try {
			Category saved = categoryRepository.saveAndFlush(category);
			auditRecorder.record("CATEGORY_UPDATE", "CATEGORY", String.valueOf(saved.getId()), saved.getVersion(),
					null);
			return categoryMapper.toResponse(saved);
		} catch (OptimisticLockingFailureException ex) {
			throw new CategoryVersionConflictException();
		}
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void deactivate(Long id) {
		Category category = categoryRepository.findById(id).orElseThrow(CategoryNotFoundException::new);
		if (!category.isActive()) {
			return;
		}
		category.deactivate();
		try {
			Category saved = categoryRepository.saveAndFlush(category);
			auditRecorder.record("CATEGORY_DEACTIVATE", "CATEGORY", String.valueOf(saved.getId()),
					saved.getVersion(), null);
		} catch (OptimisticLockingFailureException ex) {
			throw new CategoryVersionConflictException();
		}
	}

	private static void validateSort(Sort sort) {
		for (Sort.Order order : sort) {
			if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
				throw new InvalidSortException("Invalid sort field");
			}
		}
	}

	private static Pageable withIdTieBreaker(Pageable pageable) {
		if (pageable.getSort().getOrderFor("id") != null) {
			return pageable;
		}
		Sort sort = pageable.getSort().and(Sort.by(Sort.Direction.ASC, "id"));
		return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
	}

	private static String requireText(String value, String field) {
		String normalized = value == null ? null : value.trim();
		if (normalized == null || normalized.isEmpty()) {
			throw new ConstraintViolationException("Invalid " + field, Set.of());
		}
		return normalized;
	}

	private static String requireSlug(String value) {
		String normalized = requireText(value, "slug");
		if (!SLUG_PATTERN.matcher(normalized).matches()) {
			throw new ConstraintViolationException("Invalid slug", Set.of());
		}
		return normalized;
	}

	private static String normalizeDescription(String description) {
		return description == null || description.isBlank() ? null : description;
	}
}
