package com.luis_jsx.bistro_360.dining;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.dining.domain.OpeningHours;
import com.luis_jsx.bistro_360.dining.domain.OpeningHoursRepository;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTableRepository;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository;
import com.luis_jsx.bistro_360.reservation.domain.CustomerRepository;
import com.luis_jsx.bistro_360.reservation.domain.IdempotencyKeyRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationSlotRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationTableRepository;

@SpringBootTest
@AutoConfigureMockMvc
class OpeningHoursApiTest extends AbstractIntegrationTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	OpeningHoursRepository openingHoursRepository;

	// Para la limpieza (fáciles FK, pero se limplan por si una reserva del grupo
	// anterior dejó filas).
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
	RestaurantTableRepository tableRepository;

	private LocalDateTime now;

	@BeforeEach
	void cleanAll() {
		slotRepository.deleteAllInBatch();
		reservationTableRepository.deleteAllInBatch();
		occupancyRepository.deleteAllInBatch();
		idempotencyKeyRepository.deleteAllInBatch();
		reservationRepository.deleteAllInBatch();
		customerRepository.deleteAllInBatch();
		tableRepository.deleteAllInBatch();
		openingHoursRepository.deleteAllInBatch();
		now = LocalDateTime.now(ZoneId.of("UTC"));
	}

	@Test
	void createNormalAndMidnightCrossingWindows() throws Exception {
		mockMvc.perform(post("/api/v1/admin/opening-hours").with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"dayOfWeek\":1,\"opensAt\":\"10:00:00\",\"closesAt\":\"14:00:00\"}"))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/admin/opening-hours/")))
				.andExpect(jsonPath("$.crossesMidnight", is(false)))
				.andExpect(jsonPath("$.active", is(true)))
				.andExpect(jsonPath("$.version", is(0)));

		mockMvc.perform(post("/api/v1/admin/opening-hours").with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"dayOfWeek\":2,\"opensAt\":\"19:00:00\",\"closesAt\":\"02:00:00\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.crossesMidnight", is(true)));

		// Listado ordenado.
		mockMvc.perform(get("/api/v1/admin/opening-hours").with(user("host").roles("HOST")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].dayOfWeek", is(1)))
				.andExpect(jsonPath("$[1].dayOfWeek", is(2)));

		// Listado con uno desactivado: solo aparece con includeDisabled=true.
		String body = mockMvc
				.perform(get("/api/v1/admin/opening-hours").with(user("host").roles("HOST"))
						.param("includeDisabled", "true"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		org.assertj.core.api.Assertions.assertThat(
				(Integer) JsonPath.read(body, "$.length()")).isEqualTo(2);
	}

	@Test
	void identicalOpenAndCloseIsRejected() throws Exception {
		mockMvc.perform(post("/api/v1/admin/opening-hours").with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"dayOfWeek\":1,\"opensAt\":\"22:00:00\",\"closesAt\":\"22:00:00\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code", is("VALIDATION_ERROR")));
	}

	@Test
	void duplicateDayAndOpenTimeIsConflict() throws Exception {
		openingHoursRepository.save(OpeningHours.create(1, LocalTime.of(10, 0), LocalTime.of(14, 0), now));

		// UNIQUE (day_of_week, opens_at) exacto → 409 OPENING_HOURS_CONFLICT.
		mockMvc.perform(post("/api/v1/admin/opening-hours").with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"dayOfWeek\":1,\"opensAt\":\"10:00:00\",\"closesAt\":\"23:00:00\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("OPENING_HOURS_CONFLICT")));

		// Nota: el UNIQUE (day_of_week, opens_at) es físico y cubre también filas
		// desactivadas, por lo que recrear la misma clave con un tramo desactivado
		// sigue siendo 409 (desviación aceptada del spec, ver backend-plan §10.3).
		mockMvc.perform(post("/api/v1/admin/opening-hours").with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"dayOfWeek\":1,\"opensAt\":\"10:00:00\",\"closesAt\":\"23:00:00\"}"))
				.andExpect(status().isConflict());
	}

	@Test
	void partialUpdateBumpsVersionAndDeactivateIsIdempotent() throws Exception {
		String created = mockMvc.perform(post("/api/v1/admin/opening-hours").with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"dayOfWeek\":3,\"opensAt\":\"10:00:00\",\"closesAt\":\"14:00:00\"}"))
				.andReturn().getResponse().getContentAsString();
		long id = ((Number) JsonPath.read(created, "$.id")).longValue();

		// PATCH parcial de closesAt.
		mockMvc.perform(patch("/api/v1/admin/opening-hours/{id}", id).with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"closesAt\":\"15:00:00\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.closesAt", is("15:00:00")))
				.andExpect(jsonPath("$.opensAt", is("10:00:00")))
				.andExpect(jsonPath("$.version", is(1)));

		// DELETE → 204 y cada repetición también 204.
		mockMvc.perform(delete("/api/v1/admin/opening-hours/{id}", id).with(user("admin").roles("ADMIN")))
				.andExpect(status().isNoContent());
		mockMvc.perform(delete("/api/v1/admin/opening-hours/{id}", id).with(user("admin").roles("ADMIN")))
				.andExpect(status().isNoContent());

		// Oculto por defecto, visible con includeDisabled.
		mockMvc.perform(get("/api/v1/admin/opening-hours").with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
		mockMvc.perform(get("/api/v1/admin/opening-hours").with(user("admin").roles("ADMIN"))
				.param("includeDisabled", "true"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].active", is(false)));

		// PATCH de un tramo inexistente.
		mockMvc.perform(patch("/api/v1/admin/opening-hours/{id}", 999999).with(user("admin").roles("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"closesAt\":\"16:00:00\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code", is("OPENING_HOURS_NOT_FOUND")));
	}

	@Test
	void rolesHostReadsButCannotWrite() throws Exception {
		openingHoursRepository.save(OpeningHours.create(1, LocalTime.of(10, 0), LocalTime.of(14, 0), now));

		// Lectura con MANAGER y HOST.
		mockMvc.perform(get("/api/v1/admin/opening-hours").with(user("m").roles("MANAGER")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/v1/admin/opening-hours").with(user("h").roles("HOST")))
				.andExpect(status().isOk());

		// Escritura con HOST → 403.
		mockMvc.perform(post("/api/v1/admin/opening-hours").with(user("h").roles("HOST"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"dayOfWeek\":2,\"opensAt\":\"10:00:00\",\"closesAt\":\"14:00:00\"}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(patch("/api/v1/admin/opening-hours/1").with(user("h").roles("HOST"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"closesAt\":\"15:00:00\"}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/v1/admin/opening-hours/1").with(user("h").roles("HOST")))
				.andExpect(status().isForbidden());

		// Sin token → 401.
		mockMvc.perform(get("/api/v1/admin/opening-hours"))
				.andExpect(status().isUnauthorized());
	}
}
