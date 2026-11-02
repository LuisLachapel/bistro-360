package com.luis_jsx.bistro_360.dining.application;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.common.dto.PageResponse;
import com.luis_jsx.bistro_360.common.error.InvalidSortException;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTableRepository;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository;
import com.luis_jsx.bistro_360.dining.dto.TableCreateRequest;
import com.luis_jsx.bistro_360.dining.dto.TableResponse;
import com.luis_jsx.bistro_360.dining.dto.TableStatusRequest;
import com.luis_jsx.bistro_360.dining.dto.TableUpdateRequest;

import java.time.Clock;

@Service
public class TableService {

	private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "code", "capacity", "zone", "status",
			"active", "createdAt");
	private static final int CODE_MAX = 20;
	private static final int CAPACITY_MAX = 20;

	private final RestaurantTableRepository tableRepository;
	private final TableOccupancyRepository occupancyRepository;
	private final TableMapper tableMapper;
	private final Clock clock;

	public TableService(RestaurantTableRepository tableRepository, TableOccupancyRepository occupancyRepository,
			TableMapper tableMapper, Clock clock) {
		this.tableRepository = tableRepository;
		this.occupancyRepository = occupancyRepository;
		this.tableMapper = tableMapper;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public PageResponse<TableResponse> list(Pageable pageable, String zone,
			RestaurantTable.Status status, Integer capacityFrom, Integer capacityTo, Boolean includeDisabled) {
		Pageable sorted = org.springframework.data.domain.PageRequest.of(pageable.getPageNumber(),
				pageable.getPageSize(), adminSort(pageable));
		Page<RestaurantTable> page = tableRepository.searchAdmin(
				normalizeZone(zone),
				status,
				capacityFrom,
				capacityTo,
				Boolean.TRUE.equals(includeDisabled),
				sorted);
		return PageResponse.from(page.map(tableMapper::toResponse));
	}

	@Transactional(readOnly = true)
	public TableResponse get(Long id) {
		return tableMapper.toResponse(load(id));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public TableResponse create(TableCreateRequest request) {
		RestaurantTable table = RestaurantTable.create(
				request.code().trim(),
				request.capacity(),
				normalizeZone(request.zone()),
				LocalDateTime.now(clock));
		return persist(table);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public TableResponse update(Long id, TableUpdateRequest request) {
		RestaurantTable table = load(id);
		if (request.version() != null && !request.version().equals(table.getVersion())) {
			throw new TableVersionConflictException();
		}
		table.replaceDetails(request.code().trim(), request.capacity(), normalizeZone(request.zone()),
				LocalDateTime.now(clock));
		return persist(table);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public TableResponse changeStatus(Long id, TableStatusRequest request) {
		RestaurantTable table = load(id);
		RestaurantTable.Status status = RestaurantTable.Status.valueOf(request.status());
		if (request.version() != null && !request.version().equals(table.getVersion())) {
			throw new TableVersionConflictException();
		}
		table.changeStatus(status, LocalDateTime.now(clock));
		return persist(table);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void delete(Long id) {
		RestaurantTable table = tableRepository.findById(id).orElseThrow(TableNotFoundException::new);
		if (!table.isActive()) {
			return;
		}
		if (occupancyRepository.existsByTable_IdAndReleasedAtIsNull(id)) {
			throw new TableOccupiedException();
		}
		table.deactivate(LocalDateTime.now(clock));
		persist(table);
	}

	RestaurantTable load(Long id) {
		return tableRepository.findActiveById(id).orElseThrow(TableNotFoundException::new);
	}

	private TableResponse persist(RestaurantTable table) {
		try {
			return tableMapper.toResponse(tableRepository.saveAndFlush(table));
		} catch (DataIntegrityViolationException ex) {
			throw new TableCodeTakenException();
		}
	}

	private static String normalizeZone(String zone) {
		if (zone == null) {
			return null;
		}
		String trimmed = zone.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private static org.springframework.data.domain.Sort adminSort(Pageable pageable) {
		for (org.springframework.data.domain.Sort.Order order : pageable.getSort()) {
			if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
				throw new InvalidSortException("Invalid sort field");
			}
		}
		org.springframework.data.domain.Sort sort = pageable.getSort().isSorted() ? pageable.getSort()
				: org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "code");
		if (sort.getOrderFor("id") != null) {
			return sort;
		}
		return sort.and(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC,
				"id"));
	}
}

