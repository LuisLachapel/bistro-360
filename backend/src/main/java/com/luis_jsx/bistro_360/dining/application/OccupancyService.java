package com.luis_jsx.bistro_360.dining.application;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.common.dto.PageResponse;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTableRepository;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancy;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository;
import com.luis_jsx.bistro_360.dining.dto.OccupancyReleaseRequest;
import com.luis_jsx.bistro_360.dining.dto.OccupancySeatRequest;
import com.luis_jsx.bistro_360.dining.dto.TableOccupancyListResponse;
import com.luis_jsx.bistro_360.dining.dto.TableOccupancyResponse;
import com.luis_jsx.bistro_360.reservation.application.ReservationService;
import com.luis_jsx.bistro_360.reservation.domain.Reservation;

import java.time.Clock;

@Service
public class OccupancyService {

	private final RestaurantTableRepository tableRepository;
	private final TableOccupancyRepository occupancyRepository;
	private final TableMapper tableMapper;
	private final ReservationService reservationService;
	private final Clock clock;

	public OccupancyService(RestaurantTableRepository tableRepository,
			TableOccupancyRepository occupancyRepository, TableMapper tableMapper,
			ReservationService reservationService, Clock clock) {
		this.tableRepository = tableRepository;
		this.occupancyRepository = occupancyRepository;
		this.tableMapper = tableMapper;
		this.reservationService = reservationService;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public TableOccupancyResponse getActive(Long tableId) {
		loadTable(tableId);
		return occupancyRepository.findFirstByTable_IdAndReleasedAtIsNullOrderBySeatedAtDesc(tableId)
				.map(tableMapper::toOccupancyResponse)
				.orElseThrow(OccupancyNotFoundException::new);
	}

	@Transactional(readOnly = true)
	public TableOccupancyListResponse listOccupancy(Long tableId,
			org.springframework.data.domain.Pageable pageable) {
		loadTable(tableId);
		Optional<TableOccupancy> active = occupancyRepository
				.findFirstByTable_IdAndReleasedAtIsNullOrderBySeatedAtDesc(tableId);
		Page<TableOccupancy> history = occupancyRepository
				.findByTable_IdOrderBySeatedAtDesc(tableId, pageable);
		return new TableOccupancyListResponse(
				active.map(tableMapper::toOccupancyResponse).orElse(null),
				PageResponse.from(history.map(tableMapper::toOccupancyResponse)));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public TableOccupancyResponse seat(Long tableId, OccupancySeatRequest request) {
		RestaurantTable table = loadTable(tableId);
		if (!table.isAvailable()) {
			throw new TableOccupiedException();
		}
		occupancyRepository.findFirstByTable_IdAndReleasedAtIsNullOrderBySeatedAtDesc(tableId)
				.ifPresent(ignored -> {
					throw new TableOccupiedException();
				});

		LocalDateTime now = LocalDateTime.now(clock);
		Reservation reservation = reservationService.seatForOccupancy(request.reservationId(), now);

		TableOccupancy occupancy = TableOccupancy.seat(table, reservation.getId(), null, now,
				request.expectedReleaseAt());
		return tableMapper.toOccupancyResponse(persist(occupancy));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public TableOccupancyResponse release(Long occupancyId, OccupancyReleaseRequest request) {
		TableOccupancy occupancy = loadActive(occupancyId);
		LocalDateTime now = LocalDateTime.now(clock);

		if (request != null && request.transferToTableId() != null) {
			RestaurantTable target = tableRepository.findActiveById(request.transferToTableId())
					.orElseThrow(TableNotFoundException::new);
			if (!target.isAvailable()
					|| target.getId().equals(occupancy.getTableId())
					|| occupancyRepository.findFirstByTable_IdAndReleasedAtIsNullOrderBySeatedAtDesc(target.getId())
							.isPresent()) {
				throw new TableOccupiedException();
			}
			occupancy.release(now);
			TableOccupancy transferred = TableOccupancy.seat(target, occupancy.getReservationId(),
					occupancy.getOrderId(), now, occupancy.getExpectedReleaseAt());
			occupancyRepository.saveAndFlush(occupancy);
			return tableMapper.toOccupancyResponse(persist(transferred));
		}

		occupancy.release(now);
		return tableMapper.toOccupancyResponse(persist(occupancy));
	}

	private TableOccupancy loadActive(Long occupancyId) {
		TableOccupancy occupancy = occupancyRepository.findById(occupancyId)
				.orElseThrow(OccupancyNotFoundException::new);
		if (!occupancy.isActive()) {
			throw new OccupancyNotFoundException();
		}
		return occupancy;
	}

	private RestaurantTable loadTable(Long tableId) {
		return tableRepository.findActiveById(tableId).orElseThrow(TableNotFoundException::new);
	}

	private TableOccupancy persist(TableOccupancy occupancy) {
		try {
			return occupancyRepository.saveAndFlush(occupancy);
		} catch (DataIntegrityViolationException ex) {
			throw new TableOccupiedException();
		}
	}
}

