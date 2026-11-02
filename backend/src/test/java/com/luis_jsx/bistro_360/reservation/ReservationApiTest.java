package com.luis_jsx.bistro_360.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfig;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfigRepository;
import com.luis_jsx.bistro_360.dining.domain.OpeningHours;
import com.luis_jsx.bistro_360.dining.domain.OpeningHoursRepository;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTableRepository;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository;
import com.luis_jsx.bistro_360.reservation.application.ReservationTimeoutJob;
import com.luis_jsx.bistro_360.reservation.domain.CustomerRepository;
import com.luis_jsx.bistro_360.reservation.domain.IdempotencyKey;
import com.luis_jsx.bistro_360.reservation.domain.IdempotencyKeyRepository;
import com.luis_jsx.bistro_360.reservation.domain.Reservation;
import com.luis_jsx.bistro_360.reservation.domain.ReservationRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationSlot;
import com.luis_jsx.bistro_360.reservation.domain.ReservationSlotRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationTableRepository;
import com.luis_jsx.bistro_360.reservation.dto.ReservationCreateRequest;
import com.luis_jsx.bistro_360.reservation.dto.ReservationCustomerRequest;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class ReservationApiTest extends AbstractIntegrationTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	RestaurantTableRepository tableRepository;

	@Autowired
	OpeningHoursRepository openingHoursRepository;

	@Autowired
	TableOccupancyRepository occupancyRepository;

	@Autowired
	ReservationSlotRepository slotRepository;

	@Autowired
	ReservationTableRepository reservationTableRepository;

	@Autowired
	ReservationRepository reservationRepository;

	@Autowired
	CustomerRepository customerRepository;

	@Autowired
	IdempotencyKeyRepository idempotencyKeyRepository;

	@Autowired
	RestaurantConfigRepository configRepository;

	@Autowired
	ReservationTimeoutJob timeoutJob;

	@Autowired
	ObjectMapper objectMapper;

	LocalDateTime now;
	LocalDate futureDate; // dentro de 7 días (zona del restaurante)
	String dayOfWeekName;

	@BeforeEach
	void cleanAll() {
		// Hijos primero (FK RESTRICT).
		slotRepository.deleteAllInBatch();
		reservationTableRepository.deleteAllInBatch();
		occupancyRepository.deleteAllInBatch();
		idempotencyKeyRepository.deleteAllInBatch();
		reservationRepository.deleteAllInBatch();
		customerRepository.deleteAllInBatch();
		tableRepository.deleteAllInBatch();
		openingHoursRepository.deleteAllInBatch();

		// Config por defecto del seed (cancellation_window_hours = 24).
		RestaurantConfig config = configRepository.findAll().get(0);
		config.update(config.getTimezone(), config.getCurrency(), config.getSlotMinutes(),
				config.getMealDurationMinutes(), config.getReservationHoldMinutes(), (short) 24,
				config.getTaxRate(), config.getTipRate(), LocalDateTime.now());
		configRepository.save(config);

		ZoneId zone = ZoneId.of("America/Santo_Domingo");
		now = LocalDateTime.now(ZoneId.of("UTC"));
		futureDate = LocalDate.now(zone).plusDays(7);
		dayOfWeekName = String.valueOf(futureDate.getDayOfWeek().getValue());

		tableRepository.save(RestaurantTable.create("A", 4, "main", now));
		tableRepository.save(RestaurantTable.create("B", 6, "main", now));
		// Tramo 18:00–22:00 para el día de la reserva (90 min de comida caben).
		openingHoursRepository.save(OpeningHours.create(futureDate.getDayOfWeek().getValue(),
				LocalTime.of(18, 0), LocalTime.of(22, 0), now));
	}

	@Test
	void publicCreateValidWithHold() throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-1")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"date":"%s","startTime":"19:00:00","partySize":4,"customer":{"fullName":"Ana","email":"ana@example.com"}}
						""".formatted(futureDate)))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/reservations/")))
				.andExpect(jsonPath("$.status", is("PENDING")))
				.andExpect(jsonPath("$.holdExpiresAt", not(emptyOrNullString())))
				.andExpect(jsonPath("$.tables[0].id").isNumber())
				.andExpect(jsonPath("$.tables[0].code").isNotEmpty())
				.andReturn();

		String code = JsonPath.read(result.getResponse().getContentAsString(), "$.code");
		assertThat(code).hasSize(10);
		assertThat(reservationRepository.findByCode(code)).isPresent();
		assertThat(reservationRepository.count()).isEqualTo(1);
		// Claim de idempotencia quedó COMPLETED con la respuesta almacenada.
		assertThat(idempotencyKeyRepository.findAll().get(0).isCompleted()).isTrue();
	}

	@Test
	void publicCreateReplaysIdenticalKeyAndBody() throws Exception {
		String body = "{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":4,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
				.formatted(futureDate);

		MvcResult first = mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-R").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated()).andReturn();
		MvcResult second = mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-R").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated()).andReturn();

		String code1 = JsonPath.read(first.getResponse().getContentAsString(), "$.code");
		String code2 = JsonPath.read(second.getResponse().getContentAsString(), "$.code");
		assertThat(code1).isEqualTo(code2);
		assertThat(reservationRepository.count()).isEqualTo(1);
	}

	@Test
	void publicCreateRejectsKeyReuseWithDifferentBody() throws Exception {
		String body = "{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":4,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
				.formatted(futureDate);
		mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-X").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-X").contentType(MediaType.APPLICATION_JSON)
				.content(body.replace("\"partySize\":4", "\"partySize\":2")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("IDEMPOTENCY_KEY_REUSED")));
	}

	@Test
	void publicCreateWithoutKeyHeaderIsValidationError() throws Exception {
		mockMvc.perform(post("/api/v1/reservations")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":2,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
						.formatted(futureDate)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code", is("VALIDATION_ERROR")))
				.andExpect(jsonPath("$.errors[0].field", is("Idempotency-Key")));
	}

	@Test
	void publicCreateWithProcessingClaimIsInProgress() throws Exception {
		ReservationCreateRequest parsed = new ReservationCreateRequest(futureDate, LocalTime.of(19, 0), 4, null,
				new ReservationCustomerRequest("Ana", "ana@example.com", null));
		String canonical = objectMapper.writeValueAsString(parsed);
		String hash = java.util.HexFormat.of().formatHex(
				MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8)));

		idempotencyKeyRepository.save(IdempotencyKey.claim(
				com.luis_jsx.bistro_360.reservation.application.ReservationService.SCOPE_PUBLIC_CREATE, "K-LIVE",
				hash, 60, now));

		mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-LIVE")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":4,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
						.formatted(futureDate)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("IDEMPOTENCY_IN_PROGRESS")));
	}

	@Test
	void publicCreateOutsideOperatingHoursIs422() throws Exception {
		mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-2")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"22:30:00\",\"partySize\":2,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
						.formatted(futureDate)))
				.andExpect(status().isUnprocessableEntity())
				.andExpect(jsonPath("$.code", is("OUT_OF_OPERATING_HOURS")));
	}

	@Test
	void publicCreateSlotTakenWhenNoCompatibleTable() throws Exception {
		// Caps 2 y 3: ninguna sienta 10 y la suma tampoco alcanza.
		tableRepository.deleteAllInBatch();
		tableRepository.save(RestaurantTable.create("A", 2, "main", now));
		tableRepository.save(RestaurantTable.create("B", 3, "main", now));

		mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-3")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":10,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
						.formatted(futureDate)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("SLOT_TAKEN")));
	}

	@Test
	void outOfServiceTableIsExcludedFromCandidates() throws Exception {
		tableRepository.deleteAllInBatch();
		RestaurantTable only = tableRepository.save(RestaurantTable.create("A", 4, "main", now));
		only.changeStatus(RestaurantTable.Status.OUT_OF_SERVICE, now);
		tableRepository.save(only);

		mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-4")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":2,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
						.formatted(futureDate)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("SLOT_TAKEN")));
	}

	@Test
	void concurrentRacesForSameSlotAllowOnlyOneWinner() throws Exception {
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			final var futureDateRef = new Object() {
				final LocalDate value = futureDate;
			};
			AtomicInteger winner = new AtomicInteger();
			AtomicInteger loser = new AtomicInteger();
			Runnable task = () -> {
				try {
					start.await();
					int status = mockMvc.perform(post("/api/v1/reservations")
							.header("Idempotency-Key", java.util.UUID.randomUUID().toString())
							.contentType(MediaType.APPLICATION_JSON)
							.content("{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":4,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
									.formatted(futureDateRef.value)))
							.andReturn().getResponse().getStatus();
					if (status == 201) {
						winner.set(status);
					} else {
						loser.set(status);
					}
				} catch (Exception ignored) {
					// no-op
				}
			};
			var t1 = executor.submit(task);
			var t2 = executor.submit(task);
			start.countDown();
			t1.get(15, TimeUnit.SECONDS);
			t2.get(15, TimeUnit.SECONDS);

			assertThat(winner.get()).isEqualTo(201);
			assertThat(loser.get()).isEqualTo(409);
			assertThat(reservationRepository.count()).isEqualTo(1);
		} finally {
			executor.shutdownNow();
		}
	}

	@Test
	void crossMidnightBlocksGetNextDaySlotDate() throws Exception {
		// Tramo cruzado 22:00 → 02:00.
		openingHoursRepository.save(OpeningHours.create(futureDate.getDayOfWeek().getValue(),
				LocalTime.of(22, 0), LocalTime.of(2, 0), now));
		// El conflicto del UNIQUE (día, opens) puede chocar con el tramo 18:00 del mismo día:
		// no choca porque opens es distinto (22:00).

		String code = JsonPath.read(mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-M")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"23:30:00\",\"partySize\":2,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
						.formatted(futureDate)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "$.code");

		Reservation reservation = reservationRepository.findByCode(code).orElseThrow();
		assertThat(reservation.isCrossesMidnight()).isTrue();

		List<ReservationSlot> slots = slotRepository.findByReservationIdAndReleasedAtIsNull(reservation.getId());
		// 90 min desde 23:30 → bloques 23:30 (mismo día) y 00:00, 00:30 (día +1).
		assertThat(slots).hasSize(3);
		assertThat(slots.stream().filter(s -> s.getSlotDate().equals(futureDate)))
				.map(ReservationSlot::getSlotStart)
				.containsExactly(LocalTime.of(23, 30));
		assertThat(slots.stream().filter(s -> s.getSlotDate().equals(futureDate.plusDays(1))))
				.map(ReservationSlot::getSlotStart)
				.containsExactlyInAnyOrder(LocalTime.of(0, 0), LocalTime.of(0, 30));
	}

	@Test
	void lookupValidWrongContactAndUnknownCode() throws Exception {
		// Crear reserva pública válida primero.
		String code = JsonPath.read(mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-5")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":4,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
						.formatted(futureDate)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "$.code");

		// Lookup correcto por email.
		mockMvc.perform(post("/api/v1/reservations/lookup")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"" + code + "\",\"email\":\"ana@example.com\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.code", is(code)))
				.andExpect(jsonPath("$.tables[0].code").isNotEmpty())
				// No debe exponer customerId.
				.andExpect(jsonPath("$.customer.id").isNumber());

		// Contacto distinto → 404 sin revelar existencia.
		mockMvc.perform(post("/api/v1/reservations/lookup")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"" + code + "\",\"email\":\"other@example.com\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code", is("RESERVATION_NOT_FOUND")));

		// Código inexistente → el mismo 404.
		mockMvc.perform(post("/api/v1/reservations/lookup")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"ZZZZZZZZZZ\",\"email\":\"ana@example.com\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code", is("RESERVATION_NOT_FOUND")));
	}

	@Test
	void publicCancelWithinWindowReleasesSlots() throws Exception {
		String code = JsonPath.read(mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-6")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":4,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
						.formatted(futureDate)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "$.code");

		mockMvc.perform(post("/api/v1/reservations/{code}/cancel", code)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"ana@example.com\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("CANCELLED")))
				.andExpect(jsonPath("$.cancelledAt", not(emptyOrNullString())));

		Reservation reservation = reservationRepository.findByCode(code).orElseThrow();
		assertThat(slotRepository.findByReservationIdAndReleasedAtIsNull(reservation.getId())).isEmpty();
	}

	@Test
	void publicCancelOutsideWindowIs422() throws Exception {
		// Ventana de cancelación inalcanzable: cualquier reserva futura queda dentro.
		RestaurantConfig config = configRepository.findAll().get(0);
		config.update(config.getTimezone(), config.getCurrency(), config.getSlotMinutes(),
				config.getMealDurationMinutes(), config.getReservationHoldMinutes(), (short) 500,
				config.getTaxRate(), config.getTipRate(), LocalDateTime.now());
		configRepository.save(config);

		String code = JsonPath.read(mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-7")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":4,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
						.formatted(futureDate)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "$.code");

		mockMvc.perform(post("/api/v1/reservations/{code}/cancel", code)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"ana@example.com\"}"))
				.andExpect(status().isUnprocessableEntity())
				.andExpect(jsonPath("$.code", is("BUSINESS_RULE_VIOLATION")));
	}

	@Test
	void publicCancelSeatedReservationIs409() throws Exception {
		String code = JsonPath.read(mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-8")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":4,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
						.formatted(futureDate)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "$.code");

		Reservation reservation = reservationRepository.findByCode(code).orElseThrow();
		reservation.seat(now);
		reservationRepository.save(reservation);

		mockMvc.perform(post("/api/v1/reservations/{code}/cancel", code)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"ana@example.com\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("INVALID_STATE_TRANSITION")));
	}

	@Test
	void adminApiLifecycle() throws Exception {
		// Creación manual: nace CONFIRMED sin hold.
		String manual = mockMvc.perform(post("/api/v1/admin/reservations").with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":4,\"customer\":{\"fullName\":\"Bob\",\"email\":\"bob@example.com\"}}"
						.formatted(futureDate)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status", is("CONFIRMED")))
				.andExpect(jsonPath("$.holdExpiresAt", emptyOrNullString()))
				.andReturn().getResponse().getContentAsString();
		long id = ((Number) JsonPath.read(manual, "$.id")).longValue();
		long version = ((Number) JsonPath.read(manual, "$.version")).longValue();

		// Detalle y listado con filtro fecha/estado.
		mockMvc.perform(get("/api/v1/admin/reservations").with(user("host").roles("HOST")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)));
		mockMvc.perform(get("/api/v1/admin/reservations/{id}", id).with(user("host").roles("HOST")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.customer.fullName", is("Bob")));
		mockMvc.perform(get("/api/v1/admin/reservations").with(user("host").roles("HOST"))
				.param("date", futureDate.toString()).param("status", "CONFIRMED"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements", is(1)));

		// PUT recoloca la reserva: slots antiguos liberados y nuevos activos.
		mockMvc.perform(put("/api/v1/admin/reservations/{id}", id).with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"20:00:00\",\"partySize\":2,\"version\":%d}"
						.formatted(futureDate, version)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.startTime", is("20:00:00")));
		Reservation reservation = reservationRepository.findById(id).orElseThrow();
		assertThat(slotRepository.findByReservationIdAndReleasedAtIsNull(id)).map(ReservationSlot::getSlotStart)
				.containsExactlyInAnyOrder(LocalTime.of(20, 0), LocalTime.of(20, 30), LocalTime.of(21, 0));

		// PATCH /status transición inválida: SEATED → CANCELLED.
		reservation.seat(now);
		reservationRepository.saveAndFlush(reservation);

		mockMvc.perform(patch("/api/v1/admin/reservations/{id}/status", id).with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"CANCELLED\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("INVALID_STATE_TRANSITION")));

		// PATCH válido: SEATED → COMPLETED.
		mockMvc.perform(patch("/api/v1/admin/reservations/{id}/status", id).with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"COMPLETED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("COMPLETED")));

		// Reserva inexistente.
		mockMvc.perform(get("/api/v1/admin/reservations/{id}", 999999).with(user("admin").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code", is("RESERVATION_NOT_FOUND")));
	}

	@Test
	void adminSecurityRolesAndAuthentication() throws Exception {
		// Sin token → 401.
		mockMvc.perform(get("/api/v1/admin/reservations"))
				.andExpect(status().isUnauthorized());

		// Lectura permitida a WAITER (con restricción de día); sin reserva hoy → 200 vacío.
		mockMvc.perform(get("/api/v1/admin/reservations").with(user("w").roles("WAITER")))
				.andExpect(status().isOk());

		// Escritura con WAITER → 403.
		mockMvc.perform(post("/api/v1/admin/reservations").with(user("w").roles("WAITER"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":2,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
						.formatted(futureDate)))
				.andExpect(status().isForbidden());

		mockMvc.perform(put("/api/v1/admin/reservations/1").with(user("w").roles("WAITER"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":2}"
						.formatted(futureDate)))
				.andExpect(status().isForbidden());
	}

	@Test
	void expiredHoldIsSweptToCancelled() throws Exception {
		String code = JsonPath.read(mockMvc.perform(post("/api/v1/reservations")
				.header("Idempotency-Key", "K-9")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"date\":\"%s\",\"startTime\":\"19:00:00\",\"partySize\":4,\"customer\":{\"fullName\":\"Ana\",\"email\":\"ana@example.com\"}}"
						.formatted(futureDate)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "$.code");

		// Vencimiento inmediato + barrido del job.
		Reservation reservation = reservationRepository.findByCode(code).orElseThrow();
		Reflections_setHoldExpired(reservation);
		reservationRepository.save(reservation);

		int cancelled = timeoutJob.sweep(now.plusMinutes(1));
		assertThat(cancelled).isGreaterThanOrEqualTo(1);
		assertThat(reservationRepository.findByCode(code).orElseThrow().getStatus())
				.isEqualTo(Reservation.Status.CANCELLED);
		assertThat(slotRepository.findByReservationIdAndReleasedAtIsNull(
				reservation.getId())).isEmpty();
	}

	private void Reflections_setHoldExpired(Reservation reservation) {
		org.springframework.test.util.ReflectionTestUtils.setField(reservation, "holdExpiresAt",
				now.minusMinutes(5));
	}
}
