package com.luis_jsx.bistro_360.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

import com.jayway.jsonpath.JsonPath;
import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.auth.domain.Role;
import com.luis_jsx.bistro_360.auth.domain.RoleRepository;
import com.luis_jsx.bistro_360.auth.domain.User;
import com.luis_jsx.bistro_360.auth.domain.UserRepository;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTableRepository;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancy;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository;
import com.luis_jsx.bistro_360.menu.domain.Category;
import com.luis_jsx.bistro_360.menu.domain.CategoryRepository;
import com.luis_jsx.bistro_360.menu.domain.Dish;
import com.luis_jsx.bistro_360.menu.domain.DishRepository;
import com.luis_jsx.bistro_360.order.domain.OrderItemRepository;
import com.luis_jsx.bistro_360.order.domain.OrderRepository;
import com.luis_jsx.bistro_360.reservation.domain.Customer;
import com.luis_jsx.bistro_360.reservation.domain.CustomerRepository;
import com.luis_jsx.bistro_360.reservation.domain.Reservation;
import com.luis_jsx.bistro_360.reservation.domain.ReservationRepository;

@SpringBootTest
@AutoConfigureMockMvc
class OrderApiTest extends AbstractIntegrationTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	OrderRepository orderRepository;

	@Autowired
	OrderItemRepository orderItemRepository;

	@Autowired
	RestaurantTableRepository tableRepository;

	@Autowired
	TableOccupancyRepository occupancyRepository;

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

	@Autowired
	JdbcTemplate jdbcTemplate;

	LocalDateTime now;
	User admin;
	User manager;
	User waiter;
	User host;

	@BeforeEach
	void cleanAll() {
		wipeOrderState();
		now = LocalDateTime.now(ZoneId.of("UTC"));
		admin = user("order-admin@example.com", "ADMIN");
		manager = user("order-manager@example.com", "MANAGER");
		waiter = user("order-waiter@example.com", "WAITER");
		host = user("order-host@example.com", "HOST");
	}

	@AfterEach
	void leaveSuiteClean() {
		// La suites dependen de este contenedor singleton: sin esta limpieza el
		// ultimo test deja orders que bloquean las FK RESTRICT de otros modulos
		// (p. ej. delete de mesas en ReservationApiTest).
		wipeOrderState();
	}

	private void wipeOrderState() {
		// Hijos primero (FK RESTRICT): items -> orders -> ocupaciones -> menu/reservas/mesas.
		orderItemRepository.deleteAllInBatch();
		orderRepository.deleteAllInBatch();
		// Los operadores creados en runs anteriores quedan referenciados por
		// user_roles/refresh_token: se limpian despues de orders (created_by RESTRICT).
		jdbcTemplate.update(
				"DELETE FROM refresh_token WHERE user_id IN (SELECT id FROM users WHERE email LIKE 'order-%')");
		jdbcTemplate.update(
				"DELETE FROM user_roles WHERE user_id IN (SELECT id FROM users WHERE email LIKE 'order-%')");
		jdbcTemplate.update("DELETE FROM users WHERE email LIKE 'order-%'");
		occupancyRepository.deleteAllInBatch();
		dishRepository.deleteAllInBatch();
		categoryRepository.deleteAllInBatch();
		reservationRepository.deleteAllInBatch();
		customerRepository.deleteAllInBatch();
		tableRepository.deleteAllInBatch();
		// La config compartida con otros tests se restaura a las tasas de partida.
		jdbcTemplate.update("""
				UPDATE restaurant_config SET timezone = 'America/Santo_Domingo',
					tax_rate = 0.1800, tip_rate = 0.1000, version = 0
				WHERE id = 1
				""");
	}

	User user(String email, String roleCode) {
		Role role = roleRepository.findByCode(roleCode).orElseThrow();
		return userRepository.save(User.create(email, "encoded-password", "Operator " + roleCode,
				Set.of(role), now));
	}

	RestaurantTable table(String code) {
		return tableRepository.save(RestaurantTable.create(code, 4, "main", now));
	}

	Dish dish(Category category, String name, String price, boolean available) {
		return dishRepository.save(Dish.create(category, name, null, new BigDecimal(price), null, available, now));
	}

	Category category(String name, String slug) {
		return categoryRepository.save(Category.create(name, slug, null, null));
	}

	Customer customer(String fullName) {
		return customerRepository.save(Customer.create(fullName, null, "+13051234501", now));
	}

	Reservation confirmedReservation(String code, Customer booked) {
		return reservationRepository.save(Reservation.createManual(code, booked,
				LocalDate.now(ZoneId.of("UTC")).plusDays(7),
				java.time.LocalTime.of(18, 0), java.time.LocalTime.of(19, 30), false, 2, null, now));
	}

	RequestPostProcessor authorized(User operator, String roleCode) {
		// El claim `email` alimenta created_by; la autoridad ROLE_* alimenta la matriz
		// (el post-procesador jwt() inyecta la Authentication sin pasar por el
		// convertidor real de SecurityConfig, que lee el claim `roles`).
		return jwt().jwt(j -> j.subject(operator.getEmail()).claim("email", operator.getEmail()))
				.authorities(new SimpleGrantedAuthority("ROLE_" + roleCode));
	}

	String open(User operator, String roleCode, String body) throws Exception {
		return mockMvc.perform(post("/api/v1/admin/orders").with(authorized(operator, roleCode))
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
	}

	String openDineIn(User operator, String roleCode, Long tableId) throws Exception {
		return open(operator, roleCode, "{\"channel\":\"DINE_IN\",\"tableId\":%d}".formatted(tableId));
	}

	long orderId(String body) {
		return ((Number) JsonPath.read(body, "$.id")).longValue();
	}

	String lineJson(long dishId, int quantity) {
		return "{\"dishId\":%d,\"quantity\":%d,\"notes\":\"sin cebolla\"}".formatted(dishId, quantity);
	}

	record Fixture(Long orderId, Dish dish) {
	}

	Fixture openOrderWithDish() throws Exception {
		Category category = category("Entradas", "entradas-orders");
		Dish dish = dish(category, "Empanadas", "350.00", true);
		RestaurantTable table = table("T10");
		String response = openDineIn(waiter, "WAITER", table.getId());
		return new Fixture(orderId(response), dish);
	}

	// --- Apertura: dine-in, walk-in y unicidad ---

	@Test
	void walkInOpensOrderAndCreatesOccupancyWithoutReservation() throws Exception {
		RestaurantTable table = table("T1");
		String response = openDineIn(waiter, "WAITER", table.getId());
		assertThat(response).contains("\"status\":\"OPEN\"").contains("\"channel\":\"DINE_IN\"")
				.contains("\"tableId\":" + table.getId());

		long id = orderId(response);
		Long occupancy = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM table_occupancy WHERE table_id = ? AND order_id = ?"
						+ " AND reservation_id IS NULL AND released_at IS NULL",
				Long.class, table.getId(), id);
		// Walk-in: la ocupacion se crea con order_id y sin reserva (promesa de Fase 4).
		assertThat(occupancy).isEqualTo(1);
	}

	@Test
	void dineInLinksTheExistingReservationOccupancyWithoutCreatingAnother() throws Exception {
		Customer booked = customer("Ana Reserva");
		Reservation reservation = confirmedReservation("ORDRESV01", booked);
		RestaurantTable table = table("T2");
		TableOccupancy occupancy = occupancyRepository
				.save(TableOccupancy.seat(table, reservation.getId(), null, now, null));

		long id = orderId(openDineIn(admin, "ADMIN", table.getId()));

		assertThat(occupancyRepository.findById(occupancy.getId()).orElseThrow().getOrderId())
				.isEqualTo(id);
		Long active = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM table_occupancy WHERE table_id = ? AND released_at IS NULL",
				Long.class, table.getId());
		assertThat(active).isEqualTo(1);
		Long linked = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM table_occupancy WHERE order_id = ? AND reservation_id IS NOT NULL",
				Long.class, id);
		assertThat(linked).isEqualTo(1);
	}

	@Test
	void secondOpenOnTheSameTableReturns409OrderAlreadyOpen() throws Exception {
		RestaurantTable table = table("T3");
		openDineIn(waiter, "WAITER", table.getId());
		mockMvc.perform(post("/api/v1/admin/orders").with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"channel\":\"DINE_IN\",\"tableId\":%d}".formatted(table.getId())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("ORDER_ALREADY_OPEN"));
	}

	@Test
	void channelValidationRejectsDineInWithoutTableAndTakeoutWithIt() throws Exception {
		mockMvc.perform(post("/api/v1/admin/orders").with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"channel\":\"DINE_IN\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("tableId"));

		mockMvc.perform(post("/api/v1/admin/orders").with(authorized(manager, "MANAGER"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"channel\":\"TAKEOUT\",\"tableId\":7}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("tableId"));
	}

	@Test
	void openValidatesReferencedTableReservationAndAvailability() throws Exception {
		// Mesa inexistente o desactivada -> 404 TABLE_NOT_FOUND (convencion Fase 4).
		mockMvc.perform(post("/api/v1/admin/orders").with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"channel\":\"DINE_IN\",\"tableId\":9999}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("TABLE_NOT_FOUND"));

		// Reserva desconocida -> 400 con campo reservationId.
		mockMvc.perform(post("/api/v1/admin/orders").with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"channel\":\"DELIVERY\",\"reservationId\":9999}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("reservationId"));

		// Mesa OUT_OF_SERVICE -> 409 TABLE_OCCUPIED.
		RestaurantTable outOfService = table("T9");
		jdbcTemplate.update("UPDATE restaurant_table SET status = 'OUT_OF_SERVICE' WHERE id = ?",
				outOfService.getId());
		mockMvc.perform(post("/api/v1/admin/orders").with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"channel\":\"DINE_IN\",\"tableId\":%d}".formatted(outOfService.getId())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("TABLE_OCCUPIED"));
	}

	// --- Lineas con snapshot y totales recalculados ---

	@Test
	void addItemSnapshotsAndRecalculatesTotalsForDineIn() throws Exception {
		Fixture fixture = openOrderWithDish();

		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", fixture.orderId())
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(fixture.dish().getId(), 2)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.items[0].dishName").value("Empanadas"))
				// Snapshot: el precio viaja como string decimal con 2 decimales.
				.andExpect(jsonPath("$.items[0].unitPrice").value("350.00"))
				.andExpect(jsonPath("$.items[0].quantity").value(2))
				.andExpect(jsonPath("$.items[0].lineTotal").value("700.00"))
				// Totales recalculados server-side: tax 18% y tip 10% solo DINE_IN.
				.andExpect(jsonPath("$.subtotal").value("700.00"))
				.andExpect(jsonPath("$.tax").value("126.00"))
				.andExpect(jsonPath("$.tip").value("70.00"))
				.andExpect(jsonPath("$.total").value("896.00"));
	}

	@Test
	void addItemRejectsInactiveOrUnknownDish() throws Exception {
		Fixture fixture = openOrderWithDish();
		Dish inactive = dish(category("Bebidas", "bebidas-orders"), "Agua", "50.00", false);

		// Plato disponible=false -> 400 VALIDATION_ERROR con campo dishId.
		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", fixture.orderId())
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(inactive.getId(), 1)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("dishId"));

		// Plato inexistente -> 404 DISH_NOT_FOUND.
		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", fixture.orderId())
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(9999L, 1)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("DISH_NOT_FOUND"));
	}

	@Test
	void updateAndRemoveLinesRecalculateTotals() throws Exception {
		Fixture fixture = openOrderWithDish();
		String itemBody = mockMvc.perform(post("/api/v1/admin/orders/{id}/items", fixture.orderId())
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(fixture.dish().getId(), 2)))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(
						java.nio.charset.StandardCharsets.UTF_8);
		long itemId = ((Number) JsonPath.read(itemBody, "$.items[0].id")).longValue();

		// Reduccion a 1: lineTotal 350.00 y totales recalculados.
		mockMvc.perform(patch("/api/v1/admin/orders/{id}/items/{itemId}", fixture.orderId(), itemId)
				.with(authorized(manager, "MANAGER"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":1}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].lineTotal").value("350.00"))
				.andExpect(jsonPath("$.subtotal").value("350.00"))
				.andExpect(jsonPath("$.tax").value("63.00"))
				.andExpect(jsonPath("$.tip").value("35.00"))
				.andExpect(jsonPath("$.total").value("448.00"));

		// Baja de la unica linea: pedido a cero y version incrementada.
		mockMvc.perform(delete("/api/v1/admin/orders/{id}/items/{itemId}", fixture.orderId(), itemId)
				.with(authorized(manager, "MANAGER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items").isEmpty())
				.andExpect(jsonPath("$.subtotal").value("0.00"))
				.andExpect(jsonPath("$.total").value("0.00"))
				.andExpect(jsonPath("$.version").value(greaterThanOrEqualTo(2)));
	}

	// --- Cierre de venta ---

	@Test
	void closeDineInFreezesAmountsWithVigentTipRateAndBouncesSecondClose() throws Exception {
		RestaurantTable table = table("T11");
		long id = orderId(openDineIn(manager, "MANAGER", table.getId()));
		Dish dish = dish(category("Platos", "platos-orders"), "Ropa Vieja", "500.00", true);
		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", id)
				.with(authorized(manager, "MANAGER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(dish.getId(), 2)))
				.andExpect(status().isCreated());

		// Cambio de tip_rate antes de cerrar: el cierre usa la tasa vigente del momento.
		jdbcTemplate.update("UPDATE restaurant_config SET tip_rate = 0.1500 WHERE id = 1");

		mockMvc.perform(post("/api/v1/admin/orders/{id}/close", id)
				.with(authorized(manager, "MANAGER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CLOSED"))
				.andExpect(jsonPath("$.subtotal").value("1000.00"))
				.andExpect(jsonPath("$.tax").value("180.00"))
				.andExpect(jsonPath("$.tip").value("150.00"))
				.andExpect(jsonPath("$.total").value("1330.00"))
				.andExpect(jsonPath("$.closedAt").exists())
				.andExpect(jsonPath("$.businessDate").exists());

		// Cierre repetido -> 409 INVALID_STATE_TRANSITION.
		mockMvc.perform(post("/api/v1/admin/orders/{id}/close", id)
				.with(authorized(manager, "MANAGER")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INVALID_STATE_TRANSITION"));

		// Congelado: cambiar tip_rate despues no altera el pedido cerrado.
		jdbcTemplate.update("UPDATE restaurant_config SET tip_rate = 0.5000 WHERE id = 1");
		mockMvc.perform(get("/api/v1/admin/orders/{id}", id).with(authorized(admin, "ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tip").value("150.00"))
				.andExpect(jsonPath("$.total").value("1330.00"));
	}

	@Test
	void closeTakeoutNeverGeneratesTip() throws Exception {
		long id = orderId(open(waiter, "WAITER", "{\"channel\":\"TAKEOUT\"}"));
		Dish dish = dish(category("Bebidas", "bebidas-takeout"), "Merengue", "80.00", true);
		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", id)
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(dish.getId(), 3)))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/v1/admin/orders/{id}/close", id)
				.with(authorized(manager, "MANAGER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tip").value("0.00"))
				.andExpect(jsonPath("$.tax").value("43.20"))
				.andExpect(jsonPath("$.total").value("283.20"));
	}

	@Test
	void closeReleasesTheLinkedOccupancy() throws Exception {
		RestaurantTable table = table("T12");
		long id = orderId(openDineIn(waiter, "WAITER", table.getId()));

		mockMvc.perform(post("/api/v1/admin/orders/{id}/close", id)
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isOk());

		Integer active = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM table_occupancy WHERE table_id = ? AND released_at IS NULL",
				Integer.class, table.getId());
		assertThat(active).isZero();
		Integer released = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM table_occupancy WHERE table_id = ? AND released_at IS NOT NULL AND order_id = ?",
				Integer.class, table.getId(), id);
		assertThat(released).isEqualTo(1);
	}

	// --- Cancelacion ---

	@Test
	void cancelDiscardsTipAndLeavesTheOccupancyUntouched() throws Exception {
		RestaurantTable table = table("T13");
		long id = orderId(openDineIn(waiter, "WAITER", table.getId()));
		Dish dish = dish(category("Platos", "platos-cancel"), "Toston", "400.00", true);
		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", id)
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(dish.getId(), 1)))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/v1/admin/orders/{id}/cancel", id)
				.with(authorized(admin, "ADMIN"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"cancelReason\":\"error de mesa\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"))
				.andExpect(jsonPath("$.cancelReason").value("error de mesa"))
				// Propina descartada; total = subtotal + tax.
				.andExpect(jsonPath("$.tip").value("0.00"))
				.andExpect(jsonPath("$.total").value("472.00"))
				// La cancelacion no asigna business_date (no cuenta como venta del dia).
				.andExpect(jsonPath("$.businessDate").doesNotExist());

		// 6.12: cancelar no libera la ocupacion (queda para liberar/transferir por el personal).
		Integer active = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM table_occupancy WHERE table_id = ? AND released_at IS NULL AND order_id = ?",
				Integer.class, table.getId(), id);
		assertThat(active).isEqualTo(1);
	}

	@Test
	void cancelRequiresReasonAndRejectsClosed() throws Exception {
		RestaurantTable table = table("T14");
		long id = orderId(openDineIn(waiter, "WAITER", table.getId()));

		mockMvc.perform(post("/api/v1/admin/orders/{id}/cancel", id)
				.with(authorized(admin, "ADMIN"))
				.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("cancelReason"));

		Dish dish = dish(category("Platos", "platos-closecancel"), "Ropa Vieja", "50.00", true);
		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", id)
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(dish.getId(), 1)))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/api/v1/admin/orders/{id}/close", id)
				.with(authorized(manager, "MANAGER")))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/admin/orders/{id}/cancel", id)
				.with(authorized(admin, "ADMIN"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"cancelReason\":\"tardio\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INVALID_STATE_TRANSITION"));
	}

	// --- Pedidos no OPEN rechazan lineas ---

	@Test
	void itemOperationsRejectClosedAndCancelledOrders() throws Exception {
		RestaurantTable table = table("T15");
		long id = orderId(openDineIn(waiter, "WAITER", table.getId()));
		Dish dish = dish(category("Platos", "platos-closed"), "Ropa Vieja", "500.00", true);

		mockMvc.perform(post("/api/v1/admin/orders/{id}/close", id)
				.with(authorized(manager, "MANAGER")))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", id)
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(dish.getId(), 1)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INVALID_STATE_TRANSITION"));

		mockMvc.perform(patch("/api/v1/admin/orders/{id}/items/{itemId}", id, 1L)
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":2}"))
				.andExpect(status().isConflict());

		// Cancelado tampoco admite lineas.
		long cancelId = orderId(open(waiter, "WAITER", "{\"channel\":\"TAKEOUT\"}"));
		mockMvc.perform(post("/api/v1/admin/orders/{id}/cancel", cancelId)
				.with(authorized(admin, "ADMIN"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"cancelReason\":\"prueba\"}"))
				.andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", cancelId)
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(dish.getId(), 1)))
				.andExpect(status().isConflict());
	}

	// --- Listado y detalle ---

	@Test
	void listFiltersSortWhitelistAndDetailFollowSpec() throws Exception {
		RestaurantTable table = table("T16");
		long dineInId = orderId(openDineIn(waiter, "WAITER", table.getId()));
		long takeoutId = orderId(open(waiter, "WAITER", "{\"channel\":\"TAKEOUT\"}"));

		mockMvc.perform(post("/api/v1/admin/orders/{id}/close", takeoutId)
				.with(authorized(admin, "ADMIN")))
				.andExpect(status().isOk());

		// Filtro status=OPEN: solo el dine-in abierto.
		mockMvc.perform(get("/api/v1/admin/orders").with(authorized(waiter, "WAITER"))
				.param("status", "OPEN"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].id").value((int) dineInId));

		// Filtro channel=TAKEOUT: solo el cerrado.
		mockMvc.perform(get("/api/v1/admin/orders").with(authorized(manager, "MANAGER"))
				.param("channel", "TAKEOUT"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value((int) takeoutId));

		// Sort fuera de la whitelist -> 400 INVALID_SORT.
		mockMvc.perform(get("/api/v1/admin/orders").with(authorized(waiter, "WAITER"))
				.param("sort", "total,desc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_SORT"));

		// Detalle con lineas; HOST no entra en la matriz de pedidos.
		Dish dish = dish(category("Platos", "platos-list"), "Toston", "300.00", true);
		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", dineInId)
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(dish.getId(), 1)))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/v1/admin/orders/{id}", dineInId).with(authorized(host, "HOST")))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/v1/admin/orders/{id}", dineInId).with(authorized(waiter, "WAITER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].dishName").value("Toston"));

		// Pedido inexistente -> 404 ORDER_NOT_FOUND.
		mockMvc.perform(get("/api/v1/admin/orders/{id}", 9999L).with(authorized(waiter, "WAITER")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
	}

	@Test
	void itemMissingAndInvalidQuantityBehavePerSpec() throws Exception {
		Fixture fixture = openOrderWithDish();
		Dish dish = dish(category("Platos", "platos-item404"), "Ropa Vieja", "500.00", true);

		// itemId inexistente -> ITEM_NOT_FOUND (el pedido esta OPEN).
		mockMvc.perform(patch("/api/v1/admin/orders/{id}/items/{itemId}", fixture.orderId(), 99999L)
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":2}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("ITEM_NOT_FOUND"));

		// quantity < 1 -> 400 con campo quantity.
		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", fixture.orderId())
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(dish.getId(), 0)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("quantity"));
	}

	// --- Matriz de seguridad (8.8 / spec de seguridad) ---

	@Test
	void securityMatrixRejectsUnauthorizedAndUnderPrivilegedCalls() throws Exception {
		// Sin token -> 401.
		mockMvc.perform(get("/api/v1/admin/orders"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

		// HOST no esta en la matriz de pedidos: 403 en apertura y cierre.
		RestaurantTable table = table("T17");
		mockMvc.perform(post("/api/v1/admin/orders").with(authorized(host, "HOST"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"channel\":\"DINE_IN\",\"tableId\":%d}".formatted(table.getId())))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		long id = orderId(openDineIn(admin, "ADMIN", table.getId()));

		mockMvc.perform(post("/api/v1/admin/orders/{id}/close", id).with(authorized(host, "HOST")))
				.andExpect(status().isForbidden());

		// WAITER consulta, pero NO cierra ni cancela.
		mockMvc.perform(get("/api/v1/admin/orders/{id}", id).with(authorized(waiter, "WAITER")))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/admin/orders/{id}/close", id).with(authorized(waiter, "WAITER")))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/v1/admin/orders/{id}/cancel", id)
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"cancelReason\":\"no\"}"))
				.andExpect(status().isForbidden());

		// Anadir linea SI es operable por WAITER.
		Dish dish = dish(category("Platos", "platos-sec"), "Toston", "300.00", true);
		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", id)
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(dish.getId(), 1)))
				.andExpect(status().isCreated());
	}

	// --- Ciclo end-to-end (tarea 5.2) ---

	@Test
	void walkInEndToEndOpenItemsCloseAndRelease() throws Exception {
		RestaurantTable table = table("T20");
		long id = orderId(openDineIn(waiter, "WAITER", table.getId()));

		Category cat = category("Principal", "principal-endtoend");
		Dish first = dish(cat, "Yaroa", "450.00", true);
		Dish second = dish(cat, "Cola", "90.00", true);
		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", id)
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON).content(lineJson(first.getId(), 1)))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/api/v1/admin/orders/{id}/items", id)
				.with(authorized(waiter, "WAITER"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"dishId\":%d,\"quantity\":2}".formatted(second.getId())))
				.andExpect(status().isCreated());

		// subtotal = 450 + 90*2 = 630; tax 113.40; tip 63.00; total 806.40
		mockMvc.perform(post("/api/v1/admin/orders/{id}/close", id)
				.with(authorized(manager, "MANAGER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.subtotal").value("630.00"))
				.andExpect(jsonPath("$.tax").value("113.40"))
				.andExpect(jsonPath("$.tip").value("63.00"))
				.andExpect(jsonPath("$.total").value("806.40"))
				.andExpect(jsonPath("$.businessDate").isNotEmpty());

		// Tras el cierre la mesa vuelve a admitir un pedido OPEN.
		long secondOrderId = orderId(openDineIn(admin, "ADMIN", table.getId()));
		assertThat(secondOrderId).isGreaterThan(id);
	}
}
