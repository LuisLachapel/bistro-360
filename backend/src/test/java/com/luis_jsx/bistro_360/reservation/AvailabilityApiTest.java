package com.luis_jsx.bistro_360.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.dining.domain.OpeningHours;
import com.luis_jsx.bistro_360.dining.domain.OpeningHoursRepository;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTableRepository;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository;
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
class AvailabilityApiTest extends AbstractIntegrationTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	RestaurantTableRepository tableRepository;

	@Autowired
	OpeningHoursRepository openingHoursRepository;

	@Autowired
	ReservationSlotRepository slotRepository;

	@Autowired
	ReservationTableRepository reservationTableRepository;

	@Autowired
	ReservationRepository reservationRepository;

	@Autowired
	CustomerRepository customerRepository;

	@Autowired
	TableOccupancyRepository occupancyRepository;

	@Autowired
	IdempotencyKeyRepository idempotencyKeyRepository;

	/** Un lunes futuro, con el tramo operativo sembrado en el setup. */
	private LocalDate monday;

	@BeforeEach
	void cleanAndSeed() {
		// Hijos primero (FK RESTRICT).
		slotRepository.deleteAllInBatch();
		reservationTableRepository.deleteAllInBatch();
		occupancyRepository.deleteAllInBatch();
		idempotencyKeyRepository.deleteAllInBatch();
		reservationRepository.deleteAllInBatch();
		customerRepository.deleteAllInBatch();
		openingHoursRepository.deleteAllInBatch();
		tableRepository.deleteAllInBatch();

		LocalDateTime now = LocalDateTime.now(ZoneId.of("UTC"));
		tableRepository.save(RestaurantTable.create("A", 4, "main", now));
		tableRepository.save(RestaurantTable.create("B", 6, "main", now));
		openingHoursRepository.save(
				OpeningHours.create(DayOfWeek.MONDAY.getValue(), LocalTime.of(18, 0), LocalTime.of(21, 0), now));
		monday = LocalDate.now(ZoneId.of("UTC")).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
	}

	@Test
	void slotsAreGridAlignedAndAvailable() throws Exception {
		String body = mockMvc.perform(get("/api/v1/availability")
				.param("date", monday.toString()).param("partySize", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.date").value(monday.toString()))
				.andExpect(jsonPath("$.partySize").value(2))
				.andExpect(jsonPath("$.slots.length()").value(4))
				.andReturn().getResponse().getContentAsString();

		assertThat((List<String>) JsonPath.read(body, "$.slots[*].startTime")).containsExactly(
				"18:00:00", "18:30:00", "19:00:00", "19:30:00");
		assertThat((List<Boolean>) JsonPath.read(body, "$.slots[*].available"))
				.containsExactly(Boolean.TRUE, Boolean.TRUE, Boolean.TRUE, Boolean.TRUE);
		assertThat((List<?>) JsonPath.read(body, "$.slots[0].tableIds")).hasSize(2);
	}

	@Test
	void closedDayReturnsEmptySlotList() throws Exception {
		LocalDate tuesday = monday.plusDays(1);

		mockMvc.perform(get("/api/v1/availability")
				.param("date", tuesday.toString()).param("partySize", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.slots.length()").value(0));
	}

	@Test
	void noCompatibleTableMakesAllSlotsUnavailable() throws Exception {
		mockMvc.perform(get("/api/v1/availability")
				.param("date", monday.toString()).param("partySize", "10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.slots.length()").value(4));

		String body = mockMvc.perform(get("/api/v1/availability")
				.param("date", monday.toString()).param("partySize", "10"))
				.andReturn().getResponse().getContentAsString();
		assertThat((List<Boolean>) JsonPath.read(body, "$.slots[*].available"))
				.containsExactly(false, false, false, false);
		assertThat((List<?>) JsonPath.read(body, "$.slots[0].tableIds")).isEmpty();
	}

	@Test
	void pastDateReturnsAllSlotsUnavailable() throws Exception {
		LocalDate past = LocalDate.of(2020, 1, 6); // un lunes

		String body = mockMvc.perform(get("/api/v1/availability")
				.param("date", past.toString()).param("partySize", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.slots.length()").value(4))
				.andReturn().getResponse().getContentAsString();
		assertThat((List<Boolean>) JsonPath.read(body, "$.slots[*].available"))
				.containsExactly(false, false, false, false);
		assertThat((List<?>) JsonPath.read(body, "$.slots[0].tableIds")).isEmpty();
	}

	@Test
	void tableWithActiveSlotIsExcluded() throws Exception {
		LocalDateTime now = LocalDateTime.now(ZoneId.of("UTC"));
		Customer customer = customerRepository.save(Customer.create("Ana", null, "+13051234567", now));
		Reservation reservation = reservationRepository.save(Reservation.createManual("CODE000000", customer,
				monday, LocalTime.of(18, 0), LocalTime.of(19, 30), false, 2, null, now));
		Long tableAId = tableRepository.findAll().stream()
				.filter(table -> table.getCode().equals("A")).findFirst().orElseThrow()
				.getId();
		// Ocupa los bloques de rejilla 18:00 y 18:30 de la mesa A.
		slotRepository.save(ReservationSlot.allocate(reservation, tableAId, monday, LocalTime.of(18, 0)));
		slotRepository.save(ReservationSlot.allocate(reservation, tableAId, monday, LocalTime.of(18, 30)));

		String body = mockMvc.perform(get("/api/v1/availability")
				.param("date", monday.toString()).param("partySize", "2"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();

		assertThat((List<Integer>) JsonPath.read(body, "$.slots[0].tableIds")).hasSize(1);
		assertThat((List<Integer>) JsonPath.read(body, "$.slots[2].tableIds")).hasSize(2);
		assertThat((List<Boolean>) JsonPath.read(body, "$.slots[*].available"))
				.containsExactly(Boolean.TRUE, Boolean.TRUE, Boolean.TRUE, Boolean.TRUE);
	}
}
