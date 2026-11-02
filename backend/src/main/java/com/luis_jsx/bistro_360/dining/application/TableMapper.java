package com.luis_jsx.bistro_360.dining.application;

import org.springframework.stereotype.Component;

import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancy;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository;
import com.luis_jsx.bistro_360.dining.dto.TableOccupancyResponse;
import com.luis_jsx.bistro_360.dining.dto.TableResponse;

@Component
public class TableMapper {

	private final TableOccupancyRepository occupancyRepository;

	public TableMapper(TableOccupancyRepository occupancyRepository) {
		this.occupancyRepository = occupancyRepository;
	}

	public TableResponse toResponse(RestaurantTable table) {
		var active = occupancyRepository.findFirstByTable_IdAndReleasedAtIsNullOrderBySeatedAtDesc(table.getId());
		return new TableResponse(
				table.getId(),
				table.getCode(),
				table.getCapacity(),
				table.getZone(),
				table.getStatus().name(),
				table.isActive(),
				active.map(TableOccupancy::getId).orElse(null),
				active.map(TableOccupancy::getReservationId).orElse(null),
				active.map(TableOccupancy::getOrderId).orElse(null),
				table.getVersion());
	}

	public TableOccupancyResponse toOccupancyResponse(TableOccupancy occupancy) {
		return new TableOccupancyResponse(
				occupancy.getId(),
				occupancy.getTableId(),
				occupancy.getReservationId(),
				occupancy.getOrderId(),
				occupancy.getSeatedAt(),
				occupancy.getExpectedReleaseAt(),
				occupancy.getReleasedAt());
	}
}

