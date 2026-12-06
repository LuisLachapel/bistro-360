package com.luis_jsx.bistro_360.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.reservation.application.ContactNormalizer;
import com.luis_jsx.bistro_360.reservation.application.CustomerService;
import com.luis_jsx.bistro_360.reservation.application.InvalidContactException;
import com.luis_jsx.bistro_360.reservation.domain.Customer;
import com.luis_jsx.bistro_360.reservation.domain.CustomerRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationSlotRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationTableRepository;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository;

@SpringBootTest
@AutoConfigureMockMvc
class CustomerApiTest extends AbstractIntegrationTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	CustomerService customerService;

	@Autowired
	CustomerRepository customerRepository;

	@Autowired
	ReservationRepository reservationRepository;

	@Autowired
	ReservationTableRepository reservationTableRepository;

	@Autowired
	ReservationSlotRepository slotRepository;

	@Autowired
	TableOccupancyRepository tableOccupancyRepository;

	@BeforeEach
	void cleanAll() {
		// FK RESTRICT: primero los hijos (table_occupancy -> reservation -> customer)
		slotRepository.deleteAllInBatch();
		reservationTableRepository.deleteAllInBatch();
		tableOccupancyRepository.deleteAllInBatch();
		reservationRepository.deleteAllInBatch();
		customerRepository.deleteAllInBatch();
	}

	@Test
	void listingRequiresAuthentication() throws Exception {
		mockMvc.perform(get("/api/v1/admin/customers"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void waiterCannotListCustomers() throws Exception {
		mockMvc.perform(get("/api/v1/admin/customers").with(user("w").roles("WAITER")))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminListsCustomersNormalizedAndPaginated() throws Exception {
		customerService.resolve("Ana Pérez ", "  ANA@Example.COM ", " 305-123-4567 ");
		customerService.resolve("Bo testing", null, " +52 55 1234 5678 ");

		mockMvc.perform(get("/api/v1/admin/customers").with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.content[0].fullName", is("Ana Pérez")))
				.andExpect(jsonPath("$.content[0].email", is("ana@example.com")))
				.andExpect(jsonPath("$.content[0].phone", is("+13051234567")));
	}

	@Test
	void sameContactResolvesToSingleCustomer() {
		Customer first = customerService.resolve("Ana", "ana@example.com", null);
		Customer second = customerService.resolve("Ana", "ANA@EXAMPLE.com", "  ");

		assertThat(second.getId()).isEqualTo(first.getId());
		assertThat(customerRepository.findAll()).hasSize(1);
	}

	@Test
	void searchMatchesNameEmailOrPhone() throws Exception {
		customerService.resolve("Ana", "ana@example.com", "305-123-4567");
		customerService.resolve("Bo", "bo@other.com", "+52 55 1234 5678");

		mockMvc.perform(get("/api/v1/admin/customers").with(user("admin").roles("ADMIN")).param("q", "other.com"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].fullName", is("Bo")));
	}

	@Test
	void invalidSortIsRejected() throws Exception {
		customerService.resolve("Ana", "ana@example.com", null);

		mockMvc.perform(get("/api/v1/admin/customers").with(user("admin").roles("ADMIN"))
				.param("sort", "fullName,notes"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void invalidPhoneFailsValidation() {
		assertThatThrownBy(() -> customerService.resolve("Ana", null, "definitely-not-997-xx"))
				.isInstanceOf(InvalidContactException.class);
		assertThat(customerRepository.findAll()).isEmpty();
	}

	@Test
	void emailIsLowercasedWithTrailingWhitespaceRemoved() {
		assertThat(ContactNormalizer.normalizeEmail("  ArIr@Example.COM ")).isEqualTo("arir@example.com");
	}

	@Test
	void phoneBecomesE164() {
		assertThat(ContactNormalizer.normalizePhone("(305) 123-4567")).isEqualTo("+13051234567");
		assertThat(ContactNormalizer.normalizePhone("+44123456789")).isEqualTo("+44123456789");
		assertThat(ContactNormalizer.normalizePhone("   ")).isNull();
		assertThat(ContactNormalizer.normalizePhone(null)).isNull();
	}
}
