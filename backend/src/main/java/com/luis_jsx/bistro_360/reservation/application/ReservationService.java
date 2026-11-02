package com.luis_jsx.bistro_360.reservation.application;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;
import com.luis_jsx.bistro_360.common.dto.PageResponse;
import com.luis_jsx.bistro_360.common.error.InvalidSortException;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfig;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfigRepository;
import com.luis_jsx.bistro_360.dining.domain.OpeningHours;
import com.luis_jsx.bistro_360.dining.domain.OpeningHoursRepository;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTableRepository;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancy;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository;
import com.luis_jsx.bistro_360.reservation.domain.Customer;
import com.luis_jsx.bistro_360.reservation.domain.Reservation;
import com.luis_jsx.bistro_360.reservation.domain.ReservationRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationSlot;
import com.luis_jsx.bistro_360.reservation.domain.ReservationSlotRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationTable;
import com.luis_jsx.bistro_360.reservation.domain.ReservationTableRepository;
import com.luis_jsx.bistro_360.reservation.domain.exception.HoldExpiredException;
import com.luis_jsx.bistro_360.reservation.domain.exception.OutOfOperatingHoursException;
import com.luis_jsx.bistro_360.reservation.domain.exception.ReservationNotFoundException;
import com.luis_jsx.bistro_360.reservation.domain.exception.ReservationTransitionException;
import com.luis_jsx.bistro_360.reservation.domain.exception.SlotTakenException;
import com.luis_jsx.bistro_360.reservation.dto.ReservationCancelRequest;
import com.luis_jsx.bistro_360.reservation.dto.ReservationCreateRequest;
import com.luis_jsx.bistro_360.reservation.dto.ReservationResponse;
import com.luis_jsx.bistro_360.reservation.dto.ReservationStatusUpdateRequest;
import com.luis_jsx.bistro_360.reservation.dto.ReservationUpdateRequest;

/**
 * Ciclo de vida de reservas. Toda creación/modificación opera en una única
 * transacción `READ_COMMITTED`: lock `FOR UPDATE` de mesas candidatas →
 * asignación → inserts de reserva/tables/slots → flush; el
 * `UNIQUE (table_id, slot_date, slot_start, active_slot)` arbitra el conflicto
 * → `SLOT_TAKEN`. La creación pública va envuelta en el claim atómico de
 * idempotencia (`PROCESSING` → flush → `COMPLETED` con replay exacto).
 */
@Service
public class ReservationService {

	public static final String SCOPE_PUBLIC_CREATE = "reservation.create";
	public static final int IDEMPOTENCY_TTL_MINUTES = 24 * 60;
	private static final int CODE_MAX_ATTEMPTS = 8;

	public record CreationResult(ReservationResponse response, boolean replay, Integer replayStatus,
			String replayBody) {
	}

	private final ReservationRepository reservationRepository;
	private final ReservationTableRepository reservationTableRepository;
	private final ReservationSlotRepository slotRepository;
	private final CustomerService customerService;
	private final IdempotencyService idempotencyService;
	private final RestaurantConfigRepository configRepository;
	private final OpeningHoursRepository openingHoursRepository;
	private final RestaurantTableRepository tableRepository;
	private final TableOccupancyRepository occupancyRepository;
	private final ReservationMapper mapper;
	private final ObjectMapper objectMapper;
	private final Clock clock;

	public ReservationService(ReservationRepository reservationRepository,
			ReservationTableRepository reservationTableRepository, ReservationSlotRepository slotRepository,
			CustomerService customerService, IdempotencyService idempotencyService,
			RestaurantConfigRepository configRepository, OpeningHoursRepository openingHoursRepository,
			RestaurantTableRepository tableRepository, TableOccupancyRepository occupancyRepository,
			ReservationMapper mapper, ObjectMapper objectMapper, Clock clock) {
		this.reservationRepository = reservationRepository;
		this.reservationTableRepository = reservationTableRepository;
		this.slotRepository = slotRepository;
		this.customerService = customerService;
		this.idempotencyService = idempotencyService;
		this.configRepository = configRepository;
		this.openingHoursRepository = openingHoursRepository;
		this.tableRepository = tableRepository;
		this.occupancyRepository = occupancyRepository;
		this.mapper = mapper;
		this.objectMapper = objectMapper;
		this.clock = clock;
	}

	// --- Creación pública con idempotencia ---

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public CreationResult createPublic(ReservationCreateRequest request, String idempotencyKeyValue) {
		LocalDateTime now = LocalDateTime.now(clock);
		String requestHash = sha256(serialize(request));
		IdempotencyService.ClaimResult claim = idempotencyService.claim(SCOPE_PUBLIC_CREATE,
				idempotencyKeyValue, requestHash, now, IDEMPOTENCY_TTL_MINUTES);
		if (claim.replay()) {
			return new CreationResult(null, true, claim.replayStatus(), claim.replayBody());
		}
		ReservationResponse response = createInternal(request, true, now);
		idempotencyService.complete(claim.claimed(), 201, serialize(response), now);
		return new CreationResult(response, false, null, null);
	}

	// --- Creación manual administrativa (sin hold, nace CONFIRMED) ---

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ReservationResponse createManual(ReservationCreateRequest request) {
		return createInternal(request, false, LocalDateTime.now(clock));
	}

	// --- Lookup público ---

	@Transactional(readOnly = true)
	public ReservationResponse lookup(String code, String rawEmail, String rawPhone) {
		String email = ContactNormalizer.normalizeEmail(rawEmail);
		String phone = ContactNormalizer.normalizePhone(rawPhone);
		if (email == null && phone == null) {
			throw new InvalidCustomerContactException();
		}
		Reservation reservation = reservationRepository.findByCode(code)
				.orElseThrow(ReservationNotFoundException::new);
		if (!identityMatches(reservation, email, phone)) {
			// No se revela la existencia de la reserva.
			throw new ReservationNotFoundException();
		}
		return detail(reservation);
	}

	// --- Cancelación pública ---

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ReservationResponse cancelPublic(String code, ReservationCancelRequest request) {
		String email = ContactNormalizer.normalizeEmail(request.email());
		String phone = ContactNormalizer.normalizePhone(request.phone());
		if (email == null && phone == null) {
			throw new InvalidCustomerContactException();
		}
		Reservation reservation = reservationRepository.findByCode(code)
				.orElseThrow(ReservationNotFoundException::new);
		if (!identityMatches(reservation, email, phone)) {
			throw new ReservationNotFoundException();
		}
		LocalDateTime now = LocalDateTime.now(clock);
		if (!withinCancellationWindow(reservation, now)) {
			throw new BusinessRuleViolationException("Cancellation window has closed for this reservation");
		}
		cancelInternal(reservation, now);
		return detail(reservation);
	}

	// --- Listado y detalle administrativos ---

	@Transactional(readOnly = true)
	public PageResponse<ReservationResponse> list(LocalDate date, Reservation.Status status, Long tableId,
			Long customerId, Pageable pageable) {
		Page<Reservation> page = reservationRepository.searchAdmin(date, status, tableId, customerId,
				sortedAdmin(pageable));
		return PageResponse.from(page.map(this::detail));
	}

	@Transactional(readOnly = true)
	public ReservationResponse get(Long id) {
		return detail(load(id));
	}

	// --- Sentar desde dining (POST /admin/tables/{id}/occupancy) ---

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public Reservation seatForOccupancy(Long reservationId, LocalDateTime now) {
		Reservation reservation = reservationRepository.lockById(reservationId)
				.orElseThrow(ReservationNotFoundException::new);
		if (reservation.getStatus().isSeatTarget()) {
			reservation.seat(now);
		} else if (reservation.getStatus() != Reservation.Status.SEATED) {
			throw new ReservationTransitionException(
					"No se puede sentar una reservación en estado " + reservation.getStatus());
		}
		// La comida ya no hipoteca sus slots: la ocupación activa responde por la mesa.
		slotRepository.releaseActiveByReservationId(reservationId, now);
		return reservation;
	}

	// --- Modificación administrativa (PUT): recálculo completo de slots ---

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ReservationResponse update(Long id, ReservationUpdateRequest request) {
		LocalDateTime now = LocalDateTime.now(clock);
		Reservation reservation = reservationRepository.lockById(id)
				.orElseThrow(ReservationNotFoundException::new);
		if (request.version() != null && !request.version().equals(reservation.getVersion())) {
			throw new ReservationVersionConflictException();
		}
		if (!reservation.getStatus().isSeatTarget()) {
			throw new ReservationTransitionException(
					"No se puede modificar una reservación en estado " + reservation.getStatus());
		}
		assertOperatingWindow(request.date(), request.startTime());

		// Liberar los slots propios ANTES de insertar los nuevos para no chocar
		// contra el UNIQUE de su ventana anterior.
		slotRepository.releaseActiveByReservationId(id, now);
		slotRepository.flush();
		reservationTableRepository.deleteByReservationId(id);
		reservationTableRepository.flush();

		writeDetails(reservation, request.date(), request.startTime(), request.partySize(), request.notes(),
				now);
		List<RestaurantTable> chosen = allocateTables(request.date(), request.startTime(), request.partySize());
		try {
			slotRepository.saveAll(slotsFor(reservation, chosen));
			slotRepository.flush();
		} catch (DataIntegrityViolationException slotConflict) {
			throw new SlotTakenException();
		}
		persistReservationTables(id, chosen);
		return detail(reservation);
	}

	// --- Transición administrativa (PATCH /status) ---

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ReservationResponse changeStatus(Long id, ReservationStatusUpdateRequest request) {
		LocalDateTime now = LocalDateTime.now(clock);
		Reservation reservation = reservationRepository.lockById(id)
				.orElseThrow(ReservationNotFoundException::new);
		if (request.version() != null && !request.version().equals(reservation.getVersion())) {
			throw new ReservationVersionConflictException();
		}
		Reservation.Status target = Reservation.Status.valueOf(request.status());
		switch (target) {
			case CONFIRMED -> reservation.confirm(now);
			case SEATED -> {
				if (reservation.isHoldExpired(now)) {
					throw new HoldExpiredException();
				}
				reservation.seat(now);
				// Igual que el asiento desde occupancy: la ocupación responde por la mesa.
				slotRepository.releaseActiveByReservationId(id, now);
				occupancyRepository.releaseActiveByReservationId(id, now);
			}
			case COMPLETED -> reservation.complete(now);
			case CANCELLED -> cancelInternal(reservation, now);
			case NO_SHOW -> {
				reservation.noShow(now);
				slotRepository.releaseActiveByReservationId(id, now);
				occupancyRepository.releaseActiveByReservationId(id, now);
			}
			default -> throw new ReservationTransitionException("No se puede transicionar a " + target);
		}
		return detail(reservation);
	}

	// --- Núcleo compartido de creación (pública y manual) ---

	private ReservationResponse createInternal(ReservationCreateRequest request, boolean withHold,
			LocalDateTime now) {
		assertOperatingWindow(request.date(), request.startTime());
		assertFuture(request.date(), request.startTime());
		RestaurantConfig config = configSnapshot();
		Customer customer = customerService.resolve(
				request.customer().fullName(), request.customer().email(), request.customer().phone());

		boolean crossesMidnight = crossesMidnight(request.startTime(), config.getMealDurationMinutes());
		LocalTime endTime = endTime(request.startTime(), config.getMealDurationMinutes());

		// La reserva se inserta primero (el `UNIQUE (code)` es lo único que falla
		// aquí); ante colisión se regenera el código con SecureRandom.
		Reservation reservation = null;
		for (int attempt = 0; attempt < CODE_MAX_ATTEMPTS; attempt++) {
			try {
				reservation = Reservation.createPublic(ReservationCodeGenerator.next(), customer,
						request.date(), request.startTime(), endTime, crossesMidnight, request.partySize(),
						request.notes(),
						withHold ? Duration.ofMinutes(config.getReservationHoldMinutes()) : null, now);
				if (!withHold) {
					// Creación manual: nace CONFIRMED (sin hold).
					reservation.confirm(now);
				}
				reservation = reservationRepository.saveAndFlush(reservation);
				break;
			} catch (DataIntegrityViolationException ex) {
				if (attempt == CODE_MAX_ATTEMPTS - 1) {
					throw new IllegalStateException("Could not generate a unique reservation code");
				}
			}
		}

		List<RestaurantTable> chosen = allocateTables(request.date(), request.startTime(),
				request.partySize());
		try {
			slotRepository.saveAll(slotsFor(reservation, chosen));
			slotRepository.flush();
		} catch (DataIntegrityViolationException slotConflict) {
			throw new SlotTakenException();
		}
		persistReservationTables(reservation.getId(), chosen);
		return detail(reservation);
	}

	private void cancelInternal(Reservation reservation, LocalDateTime now) {
		reservation.cancel(now);
		slotRepository.releaseActiveByReservationId(reservation.getId(), now);
		occupancyRepository.releaseActiveByReservationId(reservation.getId(), now);
	}

	// --- Asignación de mesas: lock `FOR UPDATE` + preferencia por menos mesas ---

	private List<RestaurantTable> allocateTables(LocalDate date, LocalTime startTime, Integer partySize) {
		List<RestaurantTable> candidates = tableRepository.findActiveCapacityAtLeast(partySize);
		if (candidates.isEmpty()) {
			throw new SlotTakenException();
		}
		List<Long> candidateIds = candidates.stream()
				.sorted(Comparator.comparingLong(RestaurantTable::getId))
				.map(RestaurantTable::getId)
				.toList();
		List<RestaurantTable> locked = tableRepository.lockActiveAvailableByIds(candidateIds);
		if (locked.isEmpty()) {
			throw new SlotTakenException();
		}

		// Ocupaciones activas: durante la ventana de la comida la mesa no es
		// candidata. Ventana de ocupación: seatedAt hasta expectedReleaseAt, o
		// hasta el cierre operativo si quedó flexible.
		RestaurantConfig config = configSnapshot();
		LocalDateTime mealStart = LocalDateTime.of(date, startTime);
		LocalDateTime mealEnd = mealStart.plusMinutes(config.getMealDurationMinutes());
		LocalDateTime operatingDayEnd = operatingDayEnd(date);
		List<TableOccupancy> activeOccupancies = occupancyRepository.findActiveByTableIds(candidateIds);
		locked = locked.stream()
				.filter(table -> activeOccupancies.stream()
						.noneMatch(occupancy -> occupancy.getTableId().equals(table.getId())
								&& SlotWindow.overlaps(mealStart, mealEnd, occupancy.getSeatedAt(),
										occupancy.getExpectedReleaseAt() != null
												? occupancy.getExpectedReleaseAt()
												: operatingDayEnd)))
				.toList();
		if (locked.isEmpty()) {
			throw new SlotTakenException();
		}

		locked = new ArrayList<>(locked);
		locked.sort(Comparator.comparingInt(RestaurantTable::getCapacity).thenComparing(RestaurantTable::getId));

		// Una sola mesa basta en el MVP si alguna sienta al grupo (la más ajustada).
		RestaurantTable single = locked.stream()
				.filter(table -> table.getCapacity() >= partySize)
				.findFirst()
				.orElse(null);
		if (single != null) {
			return List.of(single);
		}
		List<RestaurantTable> chosen = new ArrayList<>();
		int capacity = 0;
		for (RestaurantTable table : locked) {
			chosen.add(table);
			capacity += table.getCapacity();
			if (capacity >= partySize) {
				return chosen;
			}
		}
		throw new SlotTakenException();
	}

	private void persistReservationTables(Long reservationId, List<RestaurantTable> chosen) {
		for (RestaurantTable table : chosen) {
			reservationTableRepository.saveAndFlush(new ReservationTable(reservationId, table.getId()));
		}
	}

	private List<ReservationSlot> slotsFor(Reservation reservation, List<RestaurantTable> chosen) {
		RestaurantConfig config = configSnapshot();
		LocalDateTime start = LocalDateTime.of(reservation.getReservationDate(), reservation.getStartTime());
		int slotMinutes = config.getSlotMinutes();
		int mealDuration = config.getMealDurationMinutes();
		List<SlotWindow.SlotKey> blocks = SlotWindow.blocks(start, mealDuration, slotMinutes);
		List<ReservationSlot> slots = new ArrayList<>();
		for (RestaurantTable table : chosen) {
			for (SlotWindow.SlotKey block : blocks) {
				slots.add(ReservationSlot.allocate(reservation, table.getId(), block.slotDate(),
						block.slotStart()));
			}
		}
		return slots;
	}

	// --- Validaciones semánticas ---

	private void assertFuture(LocalDate date, LocalTime startTime) {
		RestaurantConfig config = configSnapshot();
		ZoneId zone = ZoneId.of(config.getTimezone());
		ZonedDateTime startAt = ZonedDateTime.of(date, startTime, zone);
		ZonedDateTime now = ZonedDateTime.now(clock).withZoneSameInstant(zone);
		if (!startAt.isAfter(now)) {
			throw new BusinessRuleViolationException("Reservation date must be in the future");
		}
	}

	private void assertOperatingWindow(LocalDate date, LocalTime startTime) {
		LocalDateTime startDateTime = LocalDateTime.of(date, startTime);
		LocalDateTime endDateTime = startDateTime.plusMinutes(configSnapshot().getMealDurationMinutes());
		int dayOfWeek = date.getDayOfWeek().getValue();
		List<OpeningHours> windows = openingHoursRepository
				.findByActiveTrueAndDayOfWeekOrderByOpensAtAsc(dayOfWeek);
		boolean inside = windows.stream().anyMatch(window -> {
			LocalDateTime open = LocalDateTime.of(date, window.getOpensAt());
			LocalDateTime close = LocalDateTime.of(
					window.isCrossesMidnight() ? date.plusDays(1) : date, window.getClosesAt());
			return !startDateTime.isBefore(open) && !endDateTime.isAfter(close);
		});
		if (!inside) {
			throw new OutOfOperatingHoursException();
		}
	}

	private boolean withinCancellationWindow(Reservation reservation, LocalDateTime now) {
		RestaurantConfig config = configSnapshot();
		ZoneId zone = ZoneId.of(config.getTimezone());
		ZonedDateTime startAt = ZonedDateTime.of(reservation.getReservationDate(),
				reservation.getStartTime(), zone);
		ZonedDateTime nowZoned = ZonedDateTime.now(clock).withZoneSameInstant(zone);
		if (!startAt.isAfter(nowZoned)) {
			return false;
		}
		return Duration.between(nowZoned, startAt).toHours() >= config.getCancellationWindowHours();
	}

	// --- Cosméticos y utilidades ---

	private void writeDetails(Reservation reservation, LocalDate date, LocalTime start, Integer partySize,
			String notes, LocalDateTime now) {
		RestaurantConfig config = configSnapshot();
		boolean crossesMidnight = crossesMidnight(start, config.getMealDurationMinutes());
		reservation.replaceDetails(now, date, start, endTime(start, config.getMealDurationMinutes()),
				crossesMidnight, partySize, notes);
	}

	private boolean crossesMidnight(LocalTime start, int mealDuration) {
		return start.plusMinutes(mealDuration).isBefore(start);
	}

	private LocalTime endTime(LocalTime start, int mealDuration) {
		// LocalTime es cíclica: si la comida termina al día siguiente, `endTime`
		// cae ya en la franja nocturna.
		return start.plusMinutes(mealDuration);
	}

	/**
	 * Cierre del último tramo activo del día (`slot_date`), contemplando el
	 * cruce de medianoche; sin tramos → medianoche del día siguiente.
	 */
	private LocalDateTime operatingDayEnd(LocalDate date) {
		return openingHoursRepository.findByActiveTrueAndDayOfWeekOrderByOpensAtAsc(date.getDayOfWeek().getValue())
				.stream()
				.map(window -> LocalDateTime.of(
						window.isCrossesMidnight() ? date.plusDays(1) : date, window.getClosesAt()))
				.max(LocalDateTime::compareTo)
				.orElseGet(() -> date.plusDays(1).atStartOfDay());
	}

	private boolean identityMatches(Reservation reservation, String email, String phone) {
		Customer customer = reservation.getCustomer();
		return (email != null && email.equals(customer.getEmail()))
				|| (phone != null && phone.equals(customer.getPhone()));
	}

	private Reservation load(Long id) {
		return reservationRepository.findById(id).orElseThrow(ReservationNotFoundException::new);
	}

	private ReservationResponse detail(Reservation reservation) {
		List<ReservationTable> tables = reservationTableRepository.findByReservationId(reservation.getId());
		Map<Long, String> codes = new HashMap<>();
		for (RestaurantTable table : tableRepository.findAllById(
				tables.stream().map(ReservationTable::getTableId).toList())) {
			codes.put(table.getId(), table.getCode());
		}
		return mapper.toResponse(reservation, tables, codes);
	}

	/**
	 * Orden administrativo: campos permitidos validados; por defecto
	 * `date,startTime` ascendente con `id` de desempate.
	 */
	private Pageable sortedAdmin(Pageable pageable) {
		for (Sort.Order order : pageable.getSort()) {
			if (!Set.of("date", "startTime", "id", "createdAt", "status").contains(order.getProperty())) {
				throw new InvalidSortException("Invalid sort field");
			}
		}
		Sort raw = pageable.getSort().isSorted() ? pageable.getSort()
				: Sort.by(Sort.Direction.ASC, "date", "startTime");
		// La propiedad de la entidad se llama reservationDate; `date` es el filtro/API.
		Sort sort = Sort.by(raw.stream()
				.map(order -> "date".equals(order.getProperty())
						? new Sort.Order(order.getDirection(), "reservationDate")
						: order)
				.toList());
		return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
				sort.and(Sort.by(Sort.Direction.ASC, "id")));
	}

	private RestaurantConfig configSnapshot() {
		return configRepository.findAll().iterator().next();
	}

	private String serialize(Object body) {
		try {
			return objectMapper.writeValueAsString(body);
		} catch (Exception ex) {
			throw new IllegalStateException("Could not serialize idempotency payload", ex);
		}
	}

	private static String sha256(String body) {
		try {
			byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
					.digest(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
			return java.util.HexFormat.of().formatHex(digest);
		} catch (Exception ex) {
			throw new IllegalStateException("Could not hash request body", ex);
		}
	}
}
