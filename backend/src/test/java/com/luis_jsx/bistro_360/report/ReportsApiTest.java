package com.luis_jsx.bistro_360.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import com.jayway.jsonpath.JsonPath;
import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.auth.domain.Role;
import com.luis_jsx.bistro_360.auth.domain.RoleRepository;
import com.luis_jsx.bistro_360.auth.domain.User;
import com.luis_jsx.bistro_360.auth.domain.UserRepository;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfig;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfigRepository;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTableRepository;
import com.luis_jsx.bistro_360.menu.domain.Category;
import com.luis_jsx.bistro_360.menu.domain.CategoryRepository;
import com.luis_jsx.bistro_360.menu.domain.Dish;
import com.luis_jsx.bistro_360.menu.domain.DishRepository;
import com.luis_jsx.bistro_360.order.domain.Order;
import com.luis_jsx.bistro_360.order.domain.OrderItem;
import com.luis_jsx.bistro_360.order.domain.OrderItemRepository;
import com.luis_jsx.bistro_360.order.domain.OrderRepository;
import com.luis_jsx.bistro_360.reservation.domain.Customer;
import com.luis_jsx.bistro_360.reservation.domain.CustomerRepository;
import com.luis_jsx.bistro_360.reservation.domain.Reservation;
import com.luis_jsx.bistro_360.reservation.domain.ReservationRepository;

@SpringBootTest
@AutoConfigureMockMvc
class ReportsApiTest extends AbstractIntegrationTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	OrderRepository orderRepository;

	@Autowired
	OrderItemRepository orderItemRepository;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Autowired
	RestaurantTableRepository tableRepository;

	@Autowired
	DishRepository dishRepository;

	@Autowired
	CategoryRepository categoryRepository;

	@Autowired
	ReservationRepository reservationRepository;

	@Autowired
	CustomerRepository customerRepository;

	@Autowired
	UserRepository userRepository;

	@Autowired
	RoleRepository roleRepository;

	private static final BigDecimal TAX_RATE = new BigDecimal("0.1800");
	private static final BigDecimal TIP_RATE = new BigDecimal("0.1000");

	LocalDateTime now;

	User admin;
	User manager;
	User waiter;
	User host;

	RequestPostProcessor authorized(User operator, String roleCode) {
		// El claim `email` alimenta created_by; la autoridad ROLE_* alimenta la matriz
		// (el post-procesador jwt() inyecta la Authentication sin pasar por el
		// convertidor real de SecurityConfig, que lee el claim `roles`).
		return jwt().jwt(j -> j.subject(operator.getEmail()).claim("email", operator.getEmail()))
				.authorities(new SimpleGrantedAuthority("ROLE_" + roleCode));
	}

	@BeforeEach
	void cleanAll() {
		// Hijos primero (FK RESTRICT): items -> orders -> ocupaciones -> menu/reservas/mesas.
		orderItemRepository.deleteAllInBatch();
		orderRepository.deleteAllInBatch();
		jdbcTemplate.update(
				"DELETE FROM refresh_token WHERE user_id IN (SELECT id FROM users WHERE email LIKE 'report-%')");
		jdbcTemplate.update(
				"DELETE FROM user_roles WHERE user_id IN (SELECT id FROM users WHERE email LIKE 'report-%')");
		jdbcTemplate.update("DELETE FROM users WHERE email LIKE 'report-%'");
		jdbcTemplate.update("DELETE FROM table_occupancy");
		jdbcTemplate.update("DELETE FROM dish");
		jdbcTemplate.update("DELETE FROM category");
		jdbcTemplate.update("DELETE FROM reservation");
		jdbcTemplate.update("DELETE FROM customer");
		jdbcTemplate.update("DELETE FROM restaurant_table");
		// Restaurar restaurant_config a valores por defecto.
		jdbcTemplate.update("""
				UPDATE restaurant_config SET timezone = 'America/Santo_Domingo',
					tax_rate = 0.1800, tip_rate = 0.1000, version = 0
				WHERE id = 1
				""");
		now = LocalDateTime.now(ZoneId.of("UTC"));
		admin = user("report-admin@example.com", "ADMIN");
		manager = user("report-manager@example.com", "MANAGER");
		waiter = user("report-waiter@example.com", "WAITER");
		host = user("report-host@example.com", "HOST");
	}

	@AfterEach
	void leaveSuiteClean() {
		// Contenedor singleton compartido con el resto de la suite.
		orderItemRepository.deleteAllInBatch();
		orderRepository.deleteAllInBatch();
		jdbcTemplate.update(
				"DELETE FROM refresh_token WHERE user_id IN (SELECT id FROM users WHERE email LIKE 'report-%')");
		jdbcTemplate.update(
				"DELETE FROM user_roles WHERE user_id IN (SELECT id FROM users WHERE email LIKE 'report-%')");
		jdbcTemplate.update("DELETE FROM users WHERE email LIKE 'report-%'");
	}

	User user(String email, String roleCode) {
		Role role = roleRepository.findByCode(roleCode).orElseThrow();
		return userRepository.save(User.create(email, "encoded-password", "Operator " + roleCode,
				Set.of(role), now));
	}

	RestaurantTable table(String code) {
		return tableRepository.save(RestaurantTable.create(code, 4, "main", now));
	}

	Dish dish(String name) {
		Category category = categoryRepository.save(Category.create("Platos report", "platos-report-" + name, null, null));
		return dishRepository.save(Dish.create(category, name, null, new BigDecimal("100.00"), null, true, now));
	}

	Order closedDineIn(LocalDate businessDate, String subtotal) {
		Order order = Order.open(admin, null, table("RTQ"), null, Order.Channel.DINE_IN, now);
		order.recalculateTotals(new BigDecimal(subtotal), TAX_RATE, TIP_RATE);
		order.close(now, businessDate);
		return orderRepository.save(order);
	}

	Order closedTakeout(LocalDate businessDate, String subtotal) {
		Order order = Order.open(admin, null, null, null, Order.Channel.TAKEOUT, now);
		order.recalculateTotals(new BigDecimal(subtotal), TAX_RATE, BigDecimal.ZERO);
		return orderRepository.save(order);
	}

	// --- 1. top-dishes ---
	@Test
	void securityMatrixNoTokenIs401() throws Exception {
		mockMvc.perform(get("/api/v1/admin/reports/top-dishes?from=2026-10-01&to=2026-10-31"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

		mockMvc.perform(get("/api/v1/admin/reports/revenue?from=2026-10-01&to=2026-10-31"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

		mockMvc.perform(get("/api/v1/admin/reports/summary?from=2026-10-01&to=2026-10-31"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

		mockMvc.perform(get("/api/v1/admin/reports/occupancy?from=2026-10-01&to=2026-10-31"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

		mockMvc.perform(get("/api/v1/admin/reports/reservations?from=2026-10-01&to=2026-10-31&groupBy=DAY"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void securityMatrixHostIs403() throws Exception {
		mockMvc.perform(get("/api/v1/admin/reports/top-dishes?from=2026-10-01&to=2026-10-31").with(authorized(host, "HOST")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		mockMvc.perform(get("/api/v1/admin/reports/revenue?from=2026-10-01&to=2026-10-31").with(authorized(host, "HOST")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		mockMvc.perform(get("/api/v1/admin/reports/summary?from=2026-10-01&to=2026-10-31").with(authorized(host, "HOST")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		mockMvc.perform(get("/api/v1/admin/reports/occupancy?from=2026-10-01&to=2026-10-31").with(authorized(host, "HOST")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		mockMvc.perform(get("/api/v1/admin/reports/reservations?from=2026-10-01&to=2026-10-31&groupBy=DAY").with(authorized(host, "HOST")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	@Test
	void securityMatrixWaiterIs403() throws Exception {
		mockMvc.perform(get("/api/v1/admin/reports/top-dishes?from=2026-10-01&to=2026-10-31").with(authorized(waiter, "WAITER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		mockMvc.perform(get("/api/v1/admin/reports/revenue?from=2026-10-01&to=2026-10-31").with(authorized(waiter, "WAITER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		mockMvc.perform(get("/api/v1/admin/reports/summary?from=2026-10-01&to=2026-10-31").with(authorized(waiter, "WAITER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		mockMvc.perform(get("/api/v1/admin/reports/occupancy?from=2026-10-01&to=2026-10-31").with(authorized(waiter, "WAITER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		mockMvc.perform(get("/api/v1/admin/reports/reservations?from=2026-10-01&to=2026-10-31&groupBy=DAY").with(authorized(waiter, "WAITER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	// --- Datos de prueba: un día completo ---

	@Test
	void endToEndFullDay() throws Exception {
		LocalDate today = LocalDate.of(2026, 11, 2);
		RestaurantTable table = table("T1");

		// 1. Pedido DINE-IN con propina
		closedDineIn(today, "1000.00"); // subtotal 1000, tax 180, tip 100, total 1280

		// 2. Pedido TAKEOUT sin propina
		Order takeoutOrder = closedTakeout(today, "500.00"); // subtotal 500, tax 90, tip 0, total 590

		// 3. Reserva NO_SHOW
		Customer customer = customer("Ana Test");
		Reservation reservation = reservationRepository.save(Reservation.createManual("RES001", customer,
				LocalDate.now(ZoneId.of("UTC")).plusDays(1),
				java.time.LocalTime.of(19, 0), java.time.LocalTime.of(21, 0), false, 2, null, now));

		// 4. Ocupación con reserva y released_at
		RestaurantTable table2 = table("T2");
		jdbcTemplate.update("INSERT INTO table_occupancy (table_id, reservation_id, order_id, seated_at, released_at) "
				+ "VALUES (?, ?, ?, ?, ?)",
				table.getId(), reservation.getId(), null,
				LocalDateTime.now(ZoneId.of("UTC")).minusHours(2),
				LocalDateTime.now(ZoneId.of("UTC")).minusHours(1));

		// 5. Ocupación walk-in activa (sin released_at, con order_id) - contará en totales pero no en promedio
		RestaurantTable table3 = table("T3");
		jdbcTemplate.update("INSERT INTO table_occupancy (table_id, reservation_id, order_id, seated_at, released_at) "
				+ "VALUES (?, ?, ?, ?, ?)",
				table3.getId(), null, takeoutOrder.getId(),
				LocalDateTime.now(ZoneId.of("UTC")).minusHours(1),
				null);

		// --- 1. top-dishes ---
		mockMvc.perform(get("/api/v1/admin/reports/top-dishes?from=2026-11-02&to=2026-11-02&groupBy=DAY")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isOk());

		// --- 2. revenue ---
		mockMvc.perform(get("/api/v1/admin/reports/revenue?from=2026-11-02&to=2026-11-02&groupBy=DAY")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isOk());

		// --- 3. summary ---
		mockMvc.perform(get("/api/v1/admin/reports/summary?from=2026-11-02&to=2026-11-02")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isOk());

		// --- 4. occupancy ---
		mockMvc.perform(get("/api/v1/admin/reports/occupancy?from=2026-11-02&to=2026-11-03")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isOk());

		// --- 5. reservations ---
		mockMvc.perform(get("/api/v1/admin/reports/reservations?from=2026-11-02&to=2026-11-02&groupBy=DAY")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isOk());
	}

	// --- Periodo vacío: debe devolver 200 con ceros ---

	@Test
	void emptyPeriodReturnsZeros() throws Exception {
		mockMvc.perform(get("/api/v1/admin/reports/summary?from=2026-01-01&to=2026-01-31")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.salesTotal").value("0.00"))
				.andExpect(jsonPath("$.tipsTotal").value("0.00"))
				.andExpect(jsonPath("$.averageTicket").value("0.00"))
				.andExpect(jsonPath("$.totalOrders").value(0))
				.andExpect(jsonPath("$.reservationsCreated").value(0))
				.andExpect(jsonPath("$.noShowCount").value(0))
				.andExpect(jsonPath("$.cancelledCount").value(0))
				.andExpect(jsonPath("$.completedReservations").value(0));

		mockMvc.perform(get("/api/v1/admin/reports/revenue?from=2026-01-01&to=2026-01-31&groupBy=DAY")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.salesTotal").value("0.00"))
				.andExpect(jsonPath("$.tipsTotal").value("0.00"))
				.andExpect(jsonPath("$.total").value("0.00"));

		mockMvc.perform(get("/api/v1/admin/reports/top-dishes?from=2026-01-01&to=2026-01-31&limit=10")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items").isEmpty());

		mockMvc.perform(get("/api/v1/admin/reports/occupancy?from=2026-01-01&to=2026-01-31")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.occupancyCount").value(0))
				.andExpect(jsonPath("$.uniqueTablesUsed").value(0))
				.andExpect(jsonPath("$.averageDurationMinutes").doesNotExist());

		mockMvc.perform(get("/api/v1/admin/reports/reservations?from=2026-01-01&to=2026-01-31&groupBy=DAY")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.total").value(0))
				.andExpect(jsonPath("$.noShowRate").value("0.0000"));
	}

	// --- Rango invertido: 400 VALIDATION_ERROR ---

	@Test
	void invertedRangeReturns400() throws Exception {
		mockMvc.perform(get("/api/v1/admin/reports/revenue?from=2026-10-31&to=2026-10-01")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("from"));

		mockMvc.perform(get("/api/v1/admin/reports/top-dishes?from=2026-10-31&to=2026-10-01&limit=10")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("from"));

		mockMvc.perform(get("/api/v1/admin/reports/summary?from=2026-10-31&to=2026-10-01")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("from"));

		mockMvc.perform(get("/api/v1/admin/reports/occupancy?from=2026-10-31&to=2026-10-01")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("from"));

		mockMvc.perform(get("/api/v1/admin/reports/reservations?from=2026-10-31&to=2026-10-01&groupBy=DAY")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("from"));
	}

	// --- groupBy fuera de whitelist: 400 VALIDATION_ERROR ---

	@Test
	void groupByOutOfWhitelistReturns400() throws Exception {
		mockMvc.perform(get("/api/v1/admin/reports/revenue?from=2026-10-01&to=2026-10-31&groupBy=HOUR")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("groupBy"));

		mockMvc.perform(get("/api/v1/admin/reports/top-dishes?from=2026-10-01&to=2026-10-31&groupBy=HOUR")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("groupBy"));

		mockMvc.perform(get("/api/v1/admin/reports/summary?from=2026-10-01&to=2026-10-31&groupBy=HOUR")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("groupBy"));

		mockMvc.perform(get("/api/v1/admin/reports/occupancy?from=2026-10-01&to=2026-10-31&groupBy=HOUR")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("groupBy"));

		mockMvc.perform(get("/api/v1/admin/reports/reservations?from=2026-10-01&to=2026-10-31&groupBy=HOUR")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("groupBy"));
	}

	// --- limit fuera de rango: 400 VALIDATION_ERROR ---

	@Test
	void limitOutOfRangeReturns400() throws Exception {
		mockMvc.perform(get("/api/v1/admin/reports/top-dishes?from=2026-10-01&to=2026-10-31&limit=0")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("limit"));

		mockMvc.perform(get("/api/v1/admin/reports/top-dishes?from=2026-10-01&to=2026-10-31&limit=101")
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("limit"));
	}

	private Customer customer(String fullName) {
		return customerRepository.save(Customer.create(fullName, null, "+13051234501", now));
	}
}