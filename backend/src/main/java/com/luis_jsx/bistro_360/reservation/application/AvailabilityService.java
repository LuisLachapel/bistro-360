package com.luis_jsx.bistro_360.reservation.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfig;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfigRepository;
import com.luis_jsx.bistro_360.dining.domain.OpeningHours;
import com.luis_jsx.bistro_360.dining.domain.OpeningHoursRepository;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTableRepository;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancy;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationSlotRepository;
import com.luis_jsx.bistro_360.reservation.dto.AvailabilityResponse;
import com.luis_jsx.bistro_360.reservation.dto.AvailabilitySlot;

/**
 * Cálculo en vivo de disponibilidad pública (sin caché; no reserva nada):
 * 1) lee `restaurant_config` (slot/meal) y los tramos activos del día;
 * 2) genera inicios candidatos alineados a la rejilla que caben en el tramo;
 * 3) por inicio, marca `available` para las mesas compatibles (capacidad ≥
 * `partySize`, actives `AVAILABLE`) que no tengan slot activo solapado ni
 * ocupación activa durante toda la comida.
 */
@Service
public class AvailabilityService {

	private final RestaurantConfigRepository configRepository;
	private final OpeningHoursRepository openingHoursRepository;
	private final RestaurantTableRepository tableRepository;
	private final TableOccupancyRepository occupancyRepository;
	private final ReservationSlotRepository slotRepository;
	private final Clock clock;

	public AvailabilityService(RestaurantConfigRepository configRepository,
			OpeningHoursRepository openingHoursRepository, RestaurantTableRepository tableRepository,
			TableOccupancyRepository occupancyRepository, ReservationSlotRepository slotRepository,
			Clock clock) {
		this.configRepository = configRepository;
		this.openingHoursRepository = openingHoursRepository;
		this.tableRepository = tableRepository;
		this.occupancyRepository = occupancyRepository;
		this.slotRepository = slotRepository;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public AvailabilityResponse availability(LocalDate date, int partySize) {
		RestaurantConfig config = configRepository.findAll().iterator().next();
		int slotMinutes = config.getSlotMinutes();
		int mealDuration = config.getMealDurationMinutes();
		ZoneId zone = ZoneId.of(config.getTimezone());

		int dayOfWeek = date.getDayOfWeek().getValue(); // 1..7, mismo contrato que opening_hours
		List<OpeningHours> windows = openingHoursRepository
				.findByActiveTrueAndDayOfWeekOrderByOpensAtAsc(dayOfWeek);
		if (windows.isEmpty()) {
			return new AvailabilityResponse(date, partySize, List.of());
		}

		// Ventanas como LocalDateTime absolutos (con cruce de medianoche).
		List<OperatingWindow> resolved = new ArrayList<>();
		for (OpeningHours window : windows) {
			LocalDateTime open = window.isCrossesMidnight()
					? LocalDateTime.of(date, window.getOpensAt())
					: LocalDateTime.of(date, window.getOpensAt());
			LocalDateTime close = window.isCrossesMidnight()
					? LocalDateTime.of(date.plusDays(1), window.getClosesAt())
					: LocalDateTime.of(date, window.getClosesAt());
			resolved.add(new OperatingWindow(open, close));
		}

		List<LocalDateTime> candidateStarts = resolved.stream()
				.flatMap(window -> SlotWindow
						.candidateStarts(window.open(), window.close(), mealDuration, slotMinutes).stream())
				.distinct()
				.sorted()
				.toList();

		// Mesas compatibles con el tamaño del grupo (activas y AVAILABLE).
		List<RestaurantTable> compatible = tableRepository.findActiveCapacityAtLeast(partySize).stream()
				.sorted(Comparator.comparingInt(RestaurantTable::getCapacity).thenComparing(RestaurantTable::getId))
				.toList();

		List<Long> idList = compatible.stream().map(RestaurantTable::getId).toList();

		// Slots activos y ocupaciones activas de mesas candidatas (pocos registros).
		List<Object[]> activeSlots = slotRepository.findActiveWindowsByTableIdsAndDates(idList,
				List.of(date, date.plusDays(1)));
		List<TableOccupancy> activeOccupancies = occupancyRepository.findActiveByTableIds(idList);

		// Fin del día operativo: cierre del último tramo activo de la fecha.
		LocalDateTime operatingDayEnd = resolved.stream().map(OperatingWindow::close)
				.max(LocalDateTime::compareTo)
				.orElseGet(() -> date.plusDays(1).atStartOfDay());

		List<AvailabilitySlot> detailed = new ArrayList<>();
		for (LocalDateTime start : candidateStarts) {
			LocalDateTime end = start.plusMinutes(mealDuration);
			List<Long> freeTables = new ArrayList<>();
			for (RestaurantTable table : compatible) {
				if (!windowAllows(resolved, start, end)) {
					continue;
				}
				boolean blocked = activeSlots.stream()
						.anyMatch(row -> row[0].equals(table.getId())
								&& SlotWindow.overlaps(start, end,
										toDateTime((LocalDate) row[1], (LocalTime) row[2]),
										toDateTime((LocalDate) row[1], (LocalTime) row[2])
												.plusMinutes(slotMinutes)));
				if (!blocked) {
					blocked = activeOccupancies.stream().anyMatch(occupancy -> occupancy.getTableId()
							.equals(table.getId())
							&& SlotWindow.overlaps(start, end, occupancy.getSeatedAt(),
									occupancyWindowEnd(occupancy, operatingDayEnd)));
				}
				if (!blocked) {
					freeTables.add(table.getId());
				}
			}
			detailed.add(new AvailabilitySlot(start.toLocalTime(), !freeTables.isEmpty(),
					java.util.Collections.unmodifiableList(freeTables)));
		}

		// Fecha pasada (en la zona del restaurante) → 200 con todos los slots
		// no disponibles; ya venían sin conflicto, así que se fuerza available=false.
		ZonedDateTime startOfDay = date.atStartOfDay(zone);
		if (startOfDay.isBefore(ZonedDateTime.now(clock).withZoneSameInstant(zone).toLocalDate()
				.atStartOfDay(zone))) {
			detailed = detailed.stream()
					.map(slot -> new AvailabilitySlot(slot.startTime(), false, List.of()))
					.toList();
		}
		return new AvailabilityResponse(date, partySize, detailed);
	}

	private static boolean windowAllows(List<OperatingWindow> resolvedRecords, LocalDateTime start,
			LocalDateTime end) {
		return resolvedRecords.stream()
				.anyMatch(window -> !start.isBefore(window.open()) && !end.isAfter(window.close()));
	}

	private record OperatingWindow(LocalDateTime open, LocalDateTime close) {
	}

	private static LocalDateTime toDateTime(LocalDate date, LocalTime time) {
		return LocalDateTime.of(date, time);
	}

	private static LocalDateTime occupancyWindowEnd(TableOccupancy occupancy, LocalDateTime operatingDayEnd) {
		return occupancy.getExpectedReleaseAt() != null ? occupancy.getExpectedReleaseAt() : operatingDayEnd;
	}
}
