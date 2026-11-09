package com.luis_jsx.bistro_360.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.auth.domain.Role;
import com.luis_jsx.bistro_360.auth.domain.RoleRepository;
import com.luis_jsx.bistro_360.auth.domain.User;
import com.luis_jsx.bistro_360.auth.domain.UserRepository;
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
import com.luis_jsx.bistro_360.report.domain.ReportOrderRepository;
import com.luis_jsx.bistro_360.report.domain.ReportPeriod;
import com.luis_jsx.bistro_360.report.domain.RevenuePeriodRow;
import com.luis_jsx.bistro_360.report.domain.TopDishRow;

/**
 * Agregaciones SQL nativas contra el contenedor singleton: agrupaciones
 * DAY/WEEK/MONTH, exactitud de `DECIMAL` y los índices que soportan las
 * consultas (comprobados contra `information_schema`, porque
 * `ddl-auto=validate` no los valida).
 */
@SpringBootTest
class ReportQueryTest extends AbstractIntegrationTest {

	private static final BigDecimal TAX_RATE = new BigDecimal("0.1800");
	private static final BigDecimal TIP_RATE = new BigDecimal("0.1000");

	@Autowired
	OrderRepository orderRepository;

	@Autowired
	OrderItemRepository orderItemRepository;

	@Autowired
	RestaurantTableRepository tableRepository;

	@Autowired
	DishRepository dishRepository;

	@Autowired
	CategoryRepository categoryRepository;

	@Autowired
	UserRepository userRepository;

	@Autowired
	RoleRepository roleRepository;

	@Autowired
	ReportOrderRepository reportOrderRepository;

	@Autowired
	JdbcTemplate jdbcTemplate;

	LocalDateTime now;

	private User admin;
	private RestaurantTable table;

	@BeforeEach
	void seedBaseline() {
		cleanAll();
		now = LocalDateTime.now(ZoneId.of("UTC"));
		admin = user();
		table = tableRepository.save(RestaurantTable.create("RTQ", 4, "main", now));
	}

	@AfterEach
	void leaveSuiteClean() {
		// Contenedor singleton compartido con el resto de la suite.
		cleanAll();
	}

	private void cleanAll() {
		// Hijos primero (FK RESTRICT): items -> orders -> menú/mesas -> operadores.
		jdbcTemplate.update("DELETE FROM order_item");
		jdbcTemplate.update("DELETE FROM orders");
		jdbcTemplate.update("DELETE FROM table_occupancy");
		jdbcTemplate.update("DELETE FROM dish");
		jdbcTemplate.update("DELETE FROM category");
		jdbcTemplate.update("DELETE FROM restaurant_table");
		jdbcTemplate.update("DELETE FROM reservation");
		jdbcTemplate.update("DELETE FROM customer");
		jdbcTemplate.update(
				"DELETE FROM refresh_token WHERE user_id IN (SELECT id FROM users WHERE email LIKE 'report-%')");
		jdbcTemplate.update(
				"DELETE FROM user_roles WHERE user_id IN (SELECT id FROM users WHERE email LIKE 'report-%')");
		jdbcTemplate.update("DELETE FROM users WHERE email LIKE 'report-%'");
		jdbcTemplate.update("""
				UPDATE restaurant_config SET timezone = 'America/Santo_Domingo',
					tax_rate = 0.1800, tip_rate = 0.1000, version = 0
				WHERE id = 1
				""");
	}

	private User user() {
		Role role = roleRepository.findByCode("ADMIN").orElseThrow();
		return userRepository.save(User.create("report-admin@example.com", "encoded-password",
				"Operator ADMIN", Set.of(role), now));
	}

	private Dish dish(String name) {
		// Use a unique category name per dish to avoid unique constraint violation (uk_category_unique_name)
		String categoryName = "Platos report - " + name;
		Category category = categoryRepository.save(Category.create(categoryName, "platos-report-" + name, null, null));
		return dishRepository.save(Dish.create(category, name, null, new BigDecimal("100.00"), null, true, now));
	}

	private void closedDineIn(LocalDate businessDate, String subtotal) {
		Order order = Order.open(admin, null, table, null, Order.Channel.DINE_IN, now);
		order.recalculateTotals(new BigDecimal(subtotal), TAX_RATE, TIP_RATE);
		order.close(now, businessDate);
		orderRepository.save(order);
	}

	/** Takeout cerrado: subtotal + 18% de tax y propina siempre en cero. */
	private Order closedTakeout(LocalDate businessDate, String subtotal) {
		Order order = Order.open(admin, null, null, null, Order.Channel.TAKEOUT, now);
		order.recalculateTotals(new BigDecimal(subtotal), TAX_RATE, BigDecimal.ZERO);
		order.close(now, businessDate);
		return orderRepository.save(order);
	}

	private void orderWithLine(LocalDate businessDate, Dish dish, int quantity) {
		Order order = Order.open(admin, null, table, null, Order.Channel.DINE_IN, now);
		// `Order` lleva @Version inicializado en 0: `save` hace MERGE y devuelve
		// otra instancia (la gestionada, con ID). Hay que conservar el retorno o
		// el `OrderItem` referenciaría un `Order` transitorio sin ID.
		order = orderRepository.save(order);
		OrderItem item = orderItemRepository.save(OrderItem.create(order, dish, quantity, null));
		order.recalculateTotals(item.getLineTotal(), TAX_RATE, TIP_RATE);
		order.close(now, businessDate);
		orderRepository.save(order);
	}

	// --- Índices (information_schema; ddl-auto=validate no los valida) ---

	@Test
	void indexesThatSupportTheQueriesExistInInformationSchema() {
		assertThat(jdbcTemplate.queryForObject("""
				SELECT COUNT(*) FROM information_schema.STATISTICS
				WHERE table_schema = DATABASE()
				  AND table_name = 'orders' AND index_name = 'idx_orders_status_business_date'
				""", Long.class)).isGreaterThanOrEqualTo(1);
		assertThat(jdbcTemplate.queryForObject("""
				SELECT COUNT(*) FROM information_schema.STATISTICS
				WHERE table_schema = DATABASE()
				  AND table_name = 'reservation' AND index_name = 'idx_reservation_date_status'
				""", Long.class)).isGreaterThanOrEqualTo(1);
	}

	// --- Agrupación DAY sobre columnas congeladas ---

	@Test
	void revenueAggregatesFrozenColumnsPerBusinessDate() {
		closedDineIn(LocalDate.of(2026, 10, 1), "1000.00"); // tip 100.00, total 1280.00
		closedTakeout(LocalDate.of(2026, 10, 3), "500.00"); // tip 0, total 590.00

		List<RevenuePeriodRow> rows = reportOrderRepository.revenueByPeriod(
				LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), ReportPeriod.DAY);

		assertThat(rows).hasSize(2);
		assertThat(rows.get(0).periodStart()).isEqualTo(LocalDate.of(2026, 10, 1));
		assertThat(rows.get(0).sales()).isEqualByComparingTo("1180.00");
		assertThat(rows.get(0).tips()).isEqualByComparingTo("100.00");
		assertThat(rows.get(0).total()).isEqualByComparingTo("1280.00");
		assertThat(rows.get(0).orderCount()).isEqualTo(1);
		assertThat(rows.get(1).periodStart()).isEqualTo(LocalDate.of(2026, 10, 3));
		assertThat(rows.get(1).sales()).isEqualByComparingTo("590.00");
		assertThat(rows.get(1).tips()).isEqualByComparingTo("0");

		var totals = reportOrderRepository.revenueTotals(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
		assertThat(totals.salesTotal()).isEqualByComparingTo("1770.00");
		assertThat(totals.tipsTotal()).isEqualByComparingTo("100.00");
		assertThat(totals.total()).isEqualByComparingTo("1870.00");
		assertThat(totals.orderCount()).isEqualTo(2);
	}

	// --- Agrupación WEEK (semana ISO que arranca lunes) ---

	@Test
	void weekGroupingCollapsesWholeIsoWeekStartingMonday() {
		// 2026-11-02 es lunes: 02 y 06 caen en la misma semana ISO.
		closedTakeout(LocalDate.of(2026, 11, 2), "100.00");
		closedTakeout(LocalDate.of(2026, 11, 6), "300.00");
		// 2026-11-09 es el lunes de la semana siguiente.
		closedTakeout(LocalDate.of(2026, 11, 9), "200.00");

		List<RevenuePeriodRow> rows = reportOrderRepository.revenueByPeriod(
				LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 15), ReportPeriod.WEEK);

		assertThat(rows).hasSize(2);
		assertThat(rows.get(0).periodStart()).isEqualTo(LocalDate.of(2026, 11, 2)); // lunes
		assertThat(rows.get(0).sales()).isEqualByComparingTo("472.00");
		assertThat(rows.get(1).periodStart()).isEqualTo(LocalDate.of(2026, 11, 9));
		assertThat(rows.get(1).sales()).isEqualByComparingTo("236.00");
	}

	// --- Agrupación MONTH (primer día del mes calendario) ---

	@Test
	void monthGroupingCollapsesWholeCalendarMonth() {
		closedTakeout(LocalDate.of(2026, 10, 15), "100.00");
		closedTakeout(LocalDate.of(2026, 10, 20), "400.00");

		List<RevenuePeriodRow> rows = reportOrderRepository.revenueByPeriod(
				LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), ReportPeriod.MONTH);

		assertThat(rows).hasSize(1);
		assertThat(rows.get(0).periodStart()).isEqualTo(LocalDate.of(2026, 10, 1));
		assertThat(rows.get(0).sales()).isEqualByComparingTo("590.00");
	}

	// --- Top de platos: snapshot sin join a dish, orden y límite ---

	@Test
	void topDishesOrdersWithSnapshotWithoutJoiningDish() {
		Dish popular = dish("Ropa Vieja");
		Dish secondary = dish("Merengue");
		orderWithLine(LocalDate.of(2026, 11, 2), popular, 3);
		orderWithLine(LocalDate.of(2026, 11, 3), secondary, 3);
		orderWithLine(LocalDate.of(2026, 11, 3), secondary, 2);

		// Cantidad y orden por soldQuantity DESC con dishId de desempate.
		List<TopDishRow> rows = reportOrderRepository.topDishes(
				LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), 2);
		assertThat(rows).hasSize(2);
		assertThat(rows.get(0).dishId()).isEqualTo(secondary.getId());
		assertThat(String.valueOf(rows.get(0).dishName())).isEqualTo("Merengue");
		assertThat(rows.get(0).soldQuantity()).isEqualTo(5);
		assertThat(rows.get(1).dishId()).isEqualTo(popular.getId());

		// LIMIT acotado: solo el primero.
		assertThat(reportOrderRepository.topDishes(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), 1))
				.hasSize(1)
				.first()
				.matches(row -> row.dishId().equals(secondary.getId()));

		// Borrado lógico posterior: el snapshot sigue listado (sin join a dish).
		popular.markDeleted(now);
		dishRepository.save(popular);
		assertThat(reportOrderRepository.topDishes(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), 10))
				.hasSize(2)
				.extracting(TopDishRow::dishName)
				.containsExactly("Merengue", "Ropa Vieja");
	}

	// --- Exactitud de DECIMAL (SUM de escala 2 nunca arrastra errores de float) ---

	@Test
	void decimalSumsStayExact() {
		// Pedidos por separado: cada tax se redondea a 2 decimales al congelar.
		// 0.10 -> tax 0.02; 0.20 -> tax 0.04; ventas = 0.12 + 0.24 = 0.36.
		closedTakeout(LocalDate.of(2026, 11, 2), "0.10");
		closedTakeout(LocalDate.of(2026, 11, 3), "0.20");

		var totals = reportOrderRepository.revenueTotals(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 3));
		assertThat(totals.salesTotal()).isEqualByComparingTo("0.36");
		assertThat(totals.tipsTotal()).isEqualByComparingTo("0");
		assertThat(totals.orderCount()).isEqualTo(2);
	}

	// --- Rango vacío: sin filas ---

	@Test
	void emptyRangeReturnsNoAggregationRows() {
		closedTakeout(LocalDate.of(2026, 11, 2), "100.00");

		assertThat(reportOrderRepository.revenueByPeriod(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31),
				ReportPeriod.DAY)).isEmpty();
		assertThat(reportOrderRepository.revenueTotals(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31))
				.orderCount()).isZero();
		assertThat(reportOrderRepository.topDishes(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), 5))
				.isEmpty();
	}
}
