package com.luis_jsx.bistro_360.dining;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTableRepository;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancy;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository;
import com.luis_jsx.bistro_360.reservation.domain.Customer;
import com.luis_jsx.bistro_360.reservation.domain.CustomerRepository;
import com.luis_jsx.bistro_360.reservation.domain.IdempotencyKeyRepository;
import com.luis_jsx.bistro_360.reservation.domain.Reservation;
import com.luis_jsx.bistro_360.reservation.domain.ReservationRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationSlotRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationTableRepository;

@SpringBootTest
@AutoConfigureMockMvc
class TableApiTest extends AbstractIntegrationTest {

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

	private LocalDateTime now;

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
	}

	@Test
	void createListDetailAndUpdateTable() throws Exception {
		String create = mockMvc.perform(post("/api/v1/admin/tables").with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"T1\",\"capacity\":4,\"zone\":\"main\"}"))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/admin/tables/")))
				.andExpect(jsonPath("$.code", is("T1")))
				.andExpect(jsonPath("$.capacity", is(4)))
				.andExpect(jsonPath("$.status", is("AVAILABLE")))
				.andExpect(jsonPath("$.active", is(true)))
				.andExpect(jsonPath("$.version", is(0)))
				.andReturn().getResponse().getContentAsString();
		long id = ((Number) com.jayway.jsonpath.JsonPath.read(create, "$.id")).longValue();

		mockMvc.perform(get("/api/v1/admin/tables").with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].code", is("T1")));

		mockMvc.perform(get("/api/v1/admin/tables/{id}", id).with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.code", is("T1")));

		mockMvc.perform(put("/api/v1/admin/tables/{id}", id).with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"T1\",\"capacity\":6,\"zone\":\"terrace\",\"version\":0}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.capacity", is(6)))
				.andExpect(jsonPath("$.zone", is("terrace")))
				.andExpect(jsonPath("$.version", is(1)));
	}

	@Test
	void createRejectsCodeTakenAmongActiveTables() throws Exception {
		tableRepository.save(RestaurantTable.create("T1", 4, "main", now));

		mockMvc.perform(post("/api/v1/admin/tables").with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"t1\",\"capacity\":2}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("TABLE_CODE_TAKEN")));

		// La mesa desactivada NO bloquea el código: se puede reutilizar.
		tableRepository.findAll().forEach(t -> {
			t.deactivate(now);
			tableRepository.save(t);
		});
		mockMvc.perform(post("/api/v1/admin/tables").with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"T1\",\"capacity\":2}"))
				.andExpect(status().isCreated());
	}

	@Test
	void createRejectsCapacityOutsideRange() throws Exception {
		mockMvc.perform(post("/api/v1/admin/tables").with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"T1\",\"capacity\":0}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code", is("VALIDATION_ERROR")))
				.andExpect(jsonPath("$.errors[0].field", is("capacity")));

		mockMvc.perform(post("/api/v1/admin/tables").with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"T1\",\"capacity\":21}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code", is("VALIDATION_ERROR")));
	}

	@Test
	void changeStatusIsIdempotentAndKeepsVersion() throws Exception {
		tableRepository.save(RestaurantTable.create("T1", 4, null, now));
		long id = tableRepository.findAll().get(0).getId();

		mockMvc.perform(patch("/api/v1/admin/tables/{id}/status", id).with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"OUT_OF_SERVICE\",\"version\":0}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("OUT_OF_SERVICE")))
				.andExpect(jsonPath("$.version", is(1)));

		// Cambiar al MISMO estado es idempotente: 200 sin incrementar la versión.
		mockMvc.perform(patch("/api/v1/admin/tables/{id}/status", id).with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"OUT_OF_SERVICE\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("OUT_OF_SERVICE")))
				.andExpect(jsonPath("$.version", is(1)));
	}

	@Test
	void deactivateFailsWhenOccupiedAndIsIdempotent() throws Exception {
		LocalDateTime now = this.now;
		RestaurantTable table = tableRepository.save(RestaurantTable.create("T1", 4, null, now));
		Customer customer = customerRepository.save(Customer.create("Ana", null, "+13051234567", now));
		Reservation reservation = reservationRepository.save(Reservation.createManual("CODE000000", customer,
				LocalDateTime.now(ZoneId.of("UTC")).toLocalDate().plusDays(7),
				java.time.LocalTime.of(18, 0), java.time.LocalTime.of(19, 30), false, 2, null, now));
		occupancyRepository.save(
				TableOccupancy.seat(table, reservation.getId(), null, now, null));
		long id = table.getId();

		mockMvc.perform(delete("/api/v1/admin/tables/{id}", id).with(user("admin").roles("ADMIN")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("TABLE_OCCUPIED")));

		// Liberar la ocupación y reintentar.
		occupancyRepository.findAll().forEach(o -> {
			o.release(now);
			occupancyRepository.save(o);
		});
		mockMvc.perform(delete("/api/v1/admin/tables/{id}", id).with(user("admin").roles("ADMIN")))
				.andExpect(status().isNoContent());

		// Desactivar de nuevo es idempotente: otra vez 204.
		mockMvc.perform(delete("/api/v1/admin/tables/{id}", id).with(user("admin").roles("ADMIN")))
				.andExpect(status().isNoContent());

		// Ya desactivada: detalle/put → 404 y no aparece en el listado normal.
		mockMvc.perform(get("/api/v1/admin/tables/{id}", id).with(user("admin").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code", is("TABLE_NOT_FOUND")));
		mockMvc.perform(put("/api/v1/admin/tables/{id}", id).with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"T1\",\"capacity\":4,\"version\":0}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code", is("TABLE_NOT_FOUND")));

		// includeDisabled=true la incluye.
		mockMvc.perform(get("/api/v1/admin/tables").with(user("admin").roles("ADMIN"))
				.param("includeDisabled", "true"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].active", is(false)));
	}

	@Test
	void updateFailsWithStaleVersion() throws Exception {
		String created = mockMvc.perform(post("/api/v1/admin/tables").with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"T1\",\"capacity\":4}"))
				.andReturn().getResponse().getContentAsString();
		long id = ((Number) com.jayway.jsonpath.JsonPath.read(created, "$.id")).longValue();

		mockMvc.perform(put("/api/v1/admin/tables/{id}", id).with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"T1\",\"capacity\":8,\"version\":5}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("TABLE_VERSION_CONFLICT")));
	}

	@Test
	void listFiltersByZoneAndCapacityAndRejectsInvalidSort() throws Exception {
		tableRepository.save(RestaurantTable.create("A", 4, "main", now));
		tableRepository.save(RestaurantTable.create("B", 6, "terrace", now));

		mockMvc.perform(get("/api/v1/admin/tables").with(user("admin").roles("ADMIN")).param("zone", "main"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].code", is("A")));

		mockMvc.perform(get("/api/v1/admin/tables").with(user("admin").roles("ADMIN"))
				.param("capacityFrom", "5").param("capacityTo", "10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].code", is("B")));

		mockMvc.perform(get("/api/v1/admin/tables").with(user("admin").roles("ADMIN"))
				.param("sort", "code,secret"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code", is("INVALID_SORT")));
	}

	@Test
	void readIsAllowedForAllStaffButOnlyAdminManagerCanWrite() throws Exception {
		mockMvc.perform(get("/api/v1/admin/tables").with(user("w").roles("WAITER")))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/admin/tables").with(user("w").roles("WAITER"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"T1\",\"capacity\":4}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(patch("/api/v1/admin/tables/1/status").with(user("w").roles("WAITER"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"OUT_OF_SERVICE\"}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/v1/admin/tables"))
				.andExpect(status().isUnauthorized());
	}
}
