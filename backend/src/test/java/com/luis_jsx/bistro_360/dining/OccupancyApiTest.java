package com.luis_jsx.bistro_360.dining;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTableRepository;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository;
import com.luis_jsx.bistro_360.reservation.application.ReservationTimeoutJob;
import com.luis_jsx.bistro_360.reservation.domain.Customer;
import com.luis_jsx.bistro_360.reservation.domain.CustomerRepository;
import com.luis_jsx.bistro_360.reservation.domain.IdempotencyKeyRepository;
import com.luis_jsx.bistro_360.reservation.domain.Reservation;
import com.luis_jsx.bistro_360.reservation.domain.ReservationRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationSlot;
import com.luis_jsx.bistro_360.reservation.domain.ReservationSlotRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationTableRepository;

@SpringBootTest
@AutoConfigureMockMvc
class OccupancyApiTest extends AbstractIntegrationTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	RestaurantTableRepository tableRepository;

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
	ReservationTimeoutJob timeoutJob;

	LocalDateTime now;
	LocalDate futureDate;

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
		now = LocalDateTime.now(ZoneId.of("UTC"));
		futureDate = LocalDate.now(ZoneId.of("UTC")).plusDays(7);
	}

	RestaurantTable table(String code) {
		return tableRepository.save(RestaurantTable.create(code, 4, "main", now));
	}

	Reservation reservation(String code, Reservation.Status desiredStatus) {
		Customer customer = customerRepository.save(Customer.create("Ana", null, "+13051234567", now));
		Reservation reservation = Reservation.createManual(code, customer,
				futureDate, LocalTime.of(18, 0), LocalTime.of(19, 30), false, 2, null, now);
		if (desiredStatus == Reservation.Status.PENDING) {
			// createManual nace CONFIRMED; para PENDING recreo con createPublic (sin hold).
			reservation = Reservation.createPublic(code, customer, futureDate, LocalTime.of(18, 0),
					LocalTime.of(19, 30), false, 2, null, null, now);
		}
		return reservationRepository.save(reservation);
	}

	String seat(long tableId, long reservationId) throws Exception {
		return mockMvc.perform(post("/api/v1/admin/tables/{id}/occupancy", tableId)
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"reservationId\":" + reservationId + "}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
	}

	@Test
	void seatingReservationMovesItToSeatedAndReleasesSlots() throws Exception {
		RestaurantTable table = table("T1");
		Reservation reservation = reservation("C000000001", Reservation.Status.CONFIRMED);
		slotRepository.save(ReservationSlot.allocate(reservation, table.getId(), futureDate, LocalTime.of(18, 0)));
		slotRepository.save(ReservationSlot.allocate(reservation, table.getId(), futureDate, LocalTime.of(18, 30)));

		String body = seat(table.getId(), reservation.getId());

		assertThat(((Number) JsonPath.read(body, "$.reservationId")).longValue())
				.isEqualTo(reservation.getId());
		assertThat(((Number) JsonPath.read(body, "$.tableId")).longValue()).isEqualTo(table.getId());
		assertThat(JsonPath.<String>read(body, "$.releasedAt")).isNull();

		Reservation reloaded = reservationRepository.findById(reservation.getId()).orElseThrow();
		assertThat(reloaded.getStatus()).isEqualTo(Reservation.Status.SEATED);
		assertThat(slotRepository.findAll().stream().allMatch(s -> !s.isActive())).isTrue();

		// La mesa aparece ocupada en el listado administrativo.
		mockMvc.perform(get("/api/v1/admin/tables").with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].currentReservationId").value(reservation.getId()))
				.andExpect(jsonPath("$.content[0].currentOrderId").doesNotExist());
	}

	@Test
	void seatingOnOutOfServiceOrOccupiedTableIs409() throws Exception {
		RestaurantTable table = table("T1");
		long reservationId1 = reservation("C000000001", Reservation.Status.CONFIRMED).getId();
		long reservationId2 = reservation("C000000002", Reservation.Status.CONFIRMED).getId();

		seat(table.getId(), reservationId1);

		// Mesa ya ocupada.
		mockMvc.perform(post("/api/v1/admin/tables/{id}/occupancy", table.getId())
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"reservationId\":" + reservationId2 + "}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("TABLE_OCCUPIED")));

	// Mesa fuera de servicio (sin ocupación): seat rehúsa igualmente.
		RestaurantTable table2 = table("T2");
		mockMvc.perform(patch("/api/v1/admin/tables/{id}/status", table2.getId())
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"OUT_OF_SERVICE\"}"))
				.andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/admin/tables/{id}/occupancy", table2.getId())
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"reservationId\":" + reservationId2 + "}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("TABLE_OCCUPIED")));
	}

	@Test
	void seatingWithoutReservationIdIsValidationError() throws Exception {
		RestaurantTable table = table("T1");
		mockMvc.perform(post("/api/v1/admin/tables/{id}/occupancy", table.getId())
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code", is("VALIDATION_ERROR")))
				.andExpect(jsonPath("$.errors[0].field", is("reservationId")));
	}

	@Test
	void seatingPendingReservationWithExpiredHoldIs410() throws Exception {
		RestaurantTable table = table("T1");
		Reservation pending = reservation("C000000001", Reservation.Status.PENDING);
		ReflectionTestUtils.setField(pending, "holdExpiresAt", now.minusMinutes(10));
		pending = reservationRepository.save(pending);

		mockMvc.perform(post("/api/v1/admin/tables/{id}/occupancy", table.getId())
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"reservationId\":" + pending.getId() + "}"))
				.andExpect(status().isGone())
				.andExpect(jsonPath("$.code", is("HOLD_EXPIRED")));

		// Tras el barrido del job la reserva queda CANCELLED y sentarla es 409.
		timeoutJob.sweep(now.plusMinutes(1));
		assertThat(reservationRepository.findById(pending.getId()).orElseThrow().getStatus())
				.isEqualTo(Reservation.Status.CANCELLED);

		mockMvc.perform(post("/api/v1/admin/tables/{id}/occupancy", table.getId())
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"reservationId\":" + pending.getId() + "}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("INVALID_STATE_TRANSITION")));
	}

	@Test
	void releaseThenTransferOccupancy() throws Exception {
		RestaurantTable tableA = table("A");
		RestaurantTable tableB = table("B");
		long reservationId = reservation("C000000001", Reservation.Status.CONFIRMED).getId();
		String body = seat(tableA.getId(), reservationId);
		long occupancyId = ((Number) JsonPath.read(body, "$.id")).longValue();

		// Transferir a una mesa ocupada → 409 y la ocupación original intacta.
		mockMvc.perform(patch("/api/v1/admin/occupancy/{id}/release", occupancyId)
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"transferToTableId\":" + tableA.getId() + "}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("TABLE_OCCUPIED")));
		assertThat(occupancyRepository.findById(occupancyId).orElseThrow().isActive()).isTrue();

		// Liberar normal.
		mockMvc.perform(patch("/api/v1/admin/occupancy/{id}/release", occupancyId)
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.releasedAt").isNotEmpty());
		assertThat(occupancyRepository.findById(occupancyId).orElseThrow().isActive()).isFalse();

		// Historial visible y sin ocupación activa.
		mockMvc.perform(get("/api/v1/admin/tables/{id}/occupancy", tableA.getId())
				.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.active").doesNotExist())
				// activa = null en la respuesta y una entrada de historial liberada.
				.andExpect(jsonPath("$.history.content", hasSize(1)))
				.andExpect(jsonPath("$.history.content[0].releasedAt").isNotEmpty());
	}

	@Test
	void releaseUnknownOrInactiveOccupancyIs404() throws Exception {
		RestaurantTable tableA = table("A");
		long reservationId = reservation("C000000001", Reservation.Status.CONFIRMED).getId();
		String body = seat(tableA.getId(), reservationId);
		long occupancyId = ((Number) JsonPath.read(body, "$.id")).longValue();

		// Liberar dos veces: la segunda no está activa → 404 OCCUPANCY_NOT_FOUND.
		mockMvc.perform(patch("/api/v1/admin/occupancy/{id}/release", occupancyId)
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isOk());
		mockMvc.perform(patch("/api/v1/admin/occupancy/{id}/release", occupancyId)
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code", is("OCCUPANCY_NOT_FOUND")));

		// Id inexistente.
		mockMvc.perform(patch("/api/v1/admin/occupancy/{id}/release", 999999)
				.with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code", is("OCCUPANCY_NOT_FOUND")));
	}

	@Test
	void rolesAndAuthentication() throws Exception {
		RestaurantTable table = table("T1");

		// Lectura permitida a WAITER.
		mockMvc.perform(get("/api/v1/admin/tables/{id}/occupancy", table.getId())
				.with(user("w").roles("WAITER")))
				.andExpect(status().isOk());

		// Escritura prohibida a WAITER/HOST no existe en specs: HOST puede escribir.
		mockMvc.perform(post("/api/v1/admin/tables/{id}/occupancy", table.getId())
				.with(user("w").roles("WAITER"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"reservationId\":1}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/v1/admin/tables/{id}/occupancy", table.getId()))
				.andExpect(status().isUnauthorized());
	}
}
