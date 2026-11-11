package com.luis_jsx.bistro_360.schema;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.luis_jsx.bistro_360.AbstractIntegrationTest;

@SpringBootTest
class SchemaMigrationTest extends AbstractIntegrationTest {

	@Autowired
	JdbcTemplate jdbcTemplate;

	@BeforeEach
	void resetSeedState() {
		// La DB es un contenedor singleton compartido por toda la suite: los
		// tests de API mutan el seed y dejan filas sueltas; las verificaciones
		// de esquema/seed de este test requieren el estado original de V1–V4.
		jdbcTemplate.update("DELETE FROM opening_hours");
		jdbcTemplate.update("DELETE FROM idempotency_key WHERE expires_at IS NOT NULL OR TRUE");
		jdbcTemplate.update("""
				UPDATE restaurant_config SET timezone = 'America/Santo_Domingo', currency = 'DOP',
					slot_minutes = 30, meal_duration_minutes = 90, reservation_hold_minutes = 15,
					cancellation_window_hours = 24, tax_rate = 0.1800, tip_rate = 0.1000, version = 0
				WHERE id = 1
				""");
	}

	@Test
	void migrationCreatesExpectedSchemaAndSeed() {
		String schema = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);

		assertThat(jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM flyway_schema_history WHERE version = '1' AND success = 1", Integer.class))
				.isEqualTo(1);

		Map<String, ColumnInfo> category = columns(schema, "category");
		assertThat(category).hasSize(9);
		assertColumn(category, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(category, "name", "varchar(80)", "NO", null, "");
		assertColumn(category, "slug", "varchar(80)", "NO", null, "");
		assertColumn(category, "description", "varchar(255)", "YES", null, "");
		assertColumn(category, "display_order", "smallint", "NO", "0", "");
		assertColumn(category, "active", "tinyint(1)", "NO", "1", "");
		assertColumn(category, "unique_name", "varchar(80)", "YES", null, "STORED GENERATED");
		assertColumn(category, "unique_slug", "varchar(80)", "YES", null, "STORED GENERATED");
		assertColumn(category, "version", "int", "NO", "0", "");
		assertThat(category.get("name").collationName()).isEqualTo("utf8mb4_0900_ai_ci");
		assertThat(category.get("slug").collationName()).isEqualTo("utf8mb4_0900_ai_ci");
		assertThat(category.get("unique_name").generationExpression().toLowerCase(Locale.ROOT))
				.contains("if(", "active", "name", "null");
		assertThat(category.get("unique_slug").generationExpression().toLowerCase(Locale.ROOT))
				.contains("if(", "active", "slug", "null");

		Map<String, ColumnInfo> config = columns(schema, "restaurant_config");
		assertThat(config).hasSize(11);
		assertColumn(config, "id", "tinyint", "NO", null, "");
		assertColumn(config, "timezone", "varchar(50)", "NO", "America/Santo_Domingo", "");
		assertColumn(config, "currency", "char(3)", "NO", "DOP", "");
		assertColumn(config, "slot_minutes", "smallint", "NO", "30", "");
		assertColumn(config, "meal_duration_minutes", "smallint", "NO", "90", "");
		assertColumn(config, "reservation_hold_minutes", "smallint", "NO", "15", "");
		assertColumn(config, "cancellation_window_hours", "smallint", "NO", "24", "");
		assertColumn(config, "tax_rate", "decimal(5,4)", "NO", "0.1800", "");
		assertColumn(config, "tip_rate", "decimal(5,4)", "NO", "0.1000", "");
		assertColumn(config, "updated_at", "datetime(6)", "NO", null, "");
		assertColumn(config, "version", "int", "NO", "0", "");

		assertThat(tableCollation(schema, "category")).isEqualTo("utf8mb4_0900_ai_ci");
		assertThat(tableCollation(schema, "restaurant_config")).isEqualTo("utf8mb4_0900_ai_ci");

		assertIndexes(schema, "category", Map.of(
				"PRIMARY", new IndexInfo(true, List.of("id")),
				"uk_category_unique_name", new IndexInfo(true, List.of("unique_name")),
				"uk_category_unique_slug", new IndexInfo(true, List.of("unique_slug")),
				"idx_category_active_order", new IndexInfo(false, List.of("active", "display_order", "name"))));
		assertIndexes(schema, "restaurant_config",
				Map.of("PRIMARY", new IndexInfo(true, List.of("id"))));

		Map<String, String> checks = checks(schema, "restaurant_config");
		assertThat(checks).hasSize(7);
		assertThat(checks.get("chk_restaurant_config_single_row")).contains("id", "=1");
		assertThat(checks.get("chk_restaurant_config_slot_minutes")).contains("slot_minutes", ">0");
		assertThat(checks.get("chk_restaurant_config_meal_duration"))
				.contains("meal_duration_minutes", ">0");
		assertThat(checks.get("chk_restaurant_config_reservation_hold"))
				.contains("reservation_hold_minutes", ">0");
		assertThat(checks.get("chk_restaurant_config_cancellation_window"))
				.contains("cancellation_window_hours", ">=0");
		assertThat(checks.get("chk_restaurant_config_tax_rate"))
				.contains("tax_rate", ">=0", "<=1");
		assertThat(checks.get("chk_restaurant_config_tip_rate"))
				.contains("tip_rate", ">=0", "<=1");

		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM restaurant_config", Integer.class))
				.isEqualTo(1);

		Map<String, Object> seed = jdbcTemplate.queryForMap("""
				SELECT id, timezone, currency, slot_minutes, meal_duration_minutes,
				       reservation_hold_minutes, cancellation_window_hours, tax_rate, tip_rate,
				       updated_at, version
				FROM restaurant_config
				WHERE id = 1
				""");
		assertThat(((Number) seed.get("id")).intValue()).isEqualTo(1);
		assertThat(seed.get("timezone")).isEqualTo("America/Santo_Domingo");
		assertThat(seed.get("currency")).isEqualTo("DOP");
		assertThat(((Number) seed.get("slot_minutes")).intValue()).isEqualTo(30);
		assertThat(((Number) seed.get("meal_duration_minutes")).intValue()).isEqualTo(90);
		assertThat(((Number) seed.get("reservation_hold_minutes")).intValue()).isEqualTo(15);
		assertThat(((Number) seed.get("cancellation_window_hours")).intValue()).isEqualTo(24);
		assertThat(seed.get("tax_rate").toString()).isEqualTo("0.1800");
		assertThat(seed.get("tip_rate").toString()).isEqualTo("0.1000");
		assertThat(seed.get("updated_at")).isInstanceOf(LocalDateTime.class);
		assertThat(((Number) seed.get("version")).intValue()).isZero();

		assertThat(jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM flyway_schema_history WHERE version = '2' AND success = 1", Integer.class))
				.isEqualTo(1);

		Map<String, ColumnInfo> roles = columns(schema, "roles");
		assertThat(roles).hasSize(3);
		assertColumn(roles, "id", "smallint", "NO", null, "");
		assertColumn(roles, "code", "varchar(20)", "NO", null, "");
		assertColumn(roles, "name", "varchar(40)", "NO", null, "");

		Map<String, ColumnInfo> users = columns(schema, "users");
		assertThat(users).hasSize(9);
		assertColumn(users, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(users, "email", "varchar(160)", "NO", null, "");
		assertColumn(users, "password_hash", "varchar(100)", "NO", null, "");
		assertColumn(users, "full_name", "varchar(120)", "NO", null, "");
		assertColumn(users, "enabled", "tinyint(1)", "NO", "1", "");
		assertColumn(users, "last_login_at", "datetime(6)", "YES", null, "");
		assertColumn(users, "created_at", "datetime(6)", "NO", null, "");
		assertColumn(users, "updated_at", "datetime(6)", "NO", null, "");
		assertColumn(users, "version", "int", "NO", "0", "");
		assertThat(users.get("email").collationName()).isEqualTo("utf8mb4_0900_ai_ci");

		Map<String, ColumnInfo> userRoles = columns(schema, "user_roles");
		assertThat(userRoles).hasSize(2);
		assertColumn(userRoles, "user_id", "bigint", "NO", null, "");
		assertColumn(userRoles, "role_id", "smallint", "NO", null, "");

		Map<String, ColumnInfo> refreshToken = columns(schema, "refresh_token");
		assertThat(refreshToken).hasSize(10);
		assertColumn(refreshToken, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(refreshToken, "family_id", "char(36)", "NO", null, "");
		assertColumn(refreshToken, "token_hash", "char(64)", "NO", null, "");
		assertColumn(refreshToken, "user_id", "bigint", "NO", null, "");
		assertColumn(refreshToken, "issued_at", "datetime(6)", "NO", null, "");
		assertColumn(refreshToken, "expires_at", "datetime(6)", "NO", null, "");
		assertColumn(refreshToken, "revoked_at", "datetime(6)", "YES", null, "");
		assertColumn(refreshToken, "replaced_by_id", "bigint", "YES", null, "");
		assertColumn(refreshToken, "user_agent", "varchar(255)", "YES", null, "");
		assertColumn(refreshToken, "ip", "varchar(45)", "YES", null, "");

		assertThat(tableCollation(schema, "roles")).isEqualTo("utf8mb4_0900_ai_ci");
		assertThat(tableCollation(schema, "users")).isEqualTo("utf8mb4_0900_ai_ci");
		assertThat(tableCollation(schema, "user_roles")).isEqualTo("utf8mb4_0900_ai_ci");
		assertThat(tableCollation(schema, "refresh_token")).isEqualTo("utf8mb4_0900_ai_ci");

		assertIndexes(schema, "roles",
				Map.of(
						"PRIMARY", new IndexInfo(true, List.of("id")),
						"uk_roles_code", new IndexInfo(true, List.of("code"))));
		assertIndexes(schema, "users",
				Map.of(
						"PRIMARY", new IndexInfo(true, List.of("id")),
						"uk_users_email", new IndexInfo(true, List.of("email"))));
		assertIndexes(schema, "user_roles",
				Map.of(
						"PRIMARY", new IndexInfo(true, List.of("user_id", "role_id")),
						"idx_user_roles_role_user", new IndexInfo(false, List.of("role_id", "user_id"))));
		assertIndexes(schema, "refresh_token",
				Map.of(
						"PRIMARY", new IndexInfo(true, List.of("id")),
						"uk_refresh_token_hash", new IndexInfo(true, List.of("token_hash")),
						"idx_refresh_token_family", new IndexInfo(false, List.of("family_id")),
						"idx_refresh_token_user", new IndexInfo(false, List.of("user_id")),
						"idx_refresh_token_replaced_by", new IndexInfo(false, List.of("replaced_by_id"))));

		assertForeignKeys(schema, "user_roles", Map.of(
				"fk_user_roles_user", new ForeignKeyInfo("users", "id"),
				"fk_user_roles_role", new ForeignKeyInfo("roles", "id")));
		assertForeignKeys(schema, "refresh_token", Map.of(
				"fk_refresh_token_user", new ForeignKeyInfo("users", "id"),
				"fk_refresh_token_replaced_by", new ForeignKeyInfo("refresh_token", "id")));

		List<Map<String, Object>> roleSeed = jdbcTemplate.queryForList(
				"SELECT id, code, name FROM roles ORDER BY id");
		assertThat(roleSeed).hasSize(4);
		assertThat(roleSeed).extracting(row -> row.get("code"))
				.containsExactly("ADMIN", "MANAGER", "HOST", "WAITER");
		assertThat(roleSeed).extracting(row -> ((Number) row.get("id")).intValue())
				.containsExactly(1, 2, 3, 4);
	}

	@Test
	void migrationV3CreatesDishSchema() {
		String schema = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);

		// El contenedor singleton se comparte con los tests de API; los datos residuales
		// son suyos, no de la migración. Comprobamos semillas tras limpiarlos.
		jdbcTemplate.update("DELETE FROM dish");

		assertThat(jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM flyway_schema_history WHERE version = '3' AND success = 1", Integer.class))
				.isEqualTo(1);

		Map<String, ColumnInfo> dish = columns(schema, "dish");
		assertThat(dish).hasSize(11);
		assertColumn(dish, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(dish, "category_id", "bigint", "NO", null, "");
		assertColumn(dish, "name", "varchar(120)", "NO", null, "");
		assertColumn(dish, "description", "text", "YES", null, "");
		assertColumn(dish, "price", "decimal(10,2)", "NO", null, "");
		assertColumn(dish, "image_url", "varchar(500)", "YES", null, "");
		assertColumn(dish, "available", "tinyint(1)", "NO", "1", "");
		assertColumn(dish, "deleted_at", "datetime(6)", "YES", null, "");
		assertColumn(dish, "version", "int", "NO", "0", "");
		assertColumn(dish, "created_at", "datetime(6)", "NO", null, "");
		assertColumn(dish, "updated_at", "datetime(6)", "NO", null, "");
		assertThat(dish.get("name").collationName()).isEqualTo("utf8mb4_0900_ai_ci");

		assertThat(tableCollation(schema, "dish")).isEqualTo("utf8mb4_0900_ai_ci");

		assertIndexes(schema, "dish", Map.of(
				"PRIMARY", new IndexInfo(true, List.of("id")),
				"idx_dish_category_availability",
				new IndexInfo(false, List.of("category_id", "available", "deleted_at")),
				"idx_dish_name", new IndexInfo(false, List.of("name"))));

		assertForeignKeys(schema, "dish", Map.of(
				"fk_dish_category", new ForeignKeyInfo("category", "id")));

		Map<String, String> checks = checks(schema, "dish");
		assertThat(checks).hasSize(1);
		assertThat(checks.get("chk_dish_price")).contains("price", ">=0");

		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM dish", Integer.class)).isZero();
	}

	@Test
	void migrationV4CreatesDiningAndReservationSchema() {
		String schema = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);

		// El contenedor singleton se comparte con los tests de API; limpiamos datos
		// residuales en orden de depedencias FK antes de asertar sobre el esquema.
		jdbcTemplate.update("DELETE FROM reservation_slot");
		jdbcTemplate.update("UPDATE table_occupancy SET reservation_id = NULL");
		jdbcTemplate.update("DELETE FROM table_occupancy");
		jdbcTemplate.update("DELETE FROM reservation_table");
		jdbcTemplate.update("DELETE FROM reservation");
		jdbcTemplate.update("DELETE FROM customer");

		assertThat(jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM flyway_schema_history WHERE version = '4' AND success = 1", Integer.class))
				.isEqualTo(1);

		Map<String, ColumnInfo> restaurantTable = columns(schema, "restaurant_table");
		assertThat(restaurantTable).hasSize(10);
		assertColumn(restaurantTable, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(restaurantTable, "code", "varchar(20)", "NO", null, "");
		assertColumn(restaurantTable, "capacity", "tinyint unsigned", "NO", null, "");
		assertColumn(restaurantTable, "zone", "varchar(40)", "YES", null, "");
		assertColumn(restaurantTable, "status", "varchar(20)", "NO", "AVAILABLE", "");
		assertColumn(restaurantTable, "active", "tinyint(1)", "NO", "1", "");
		assertColumn(restaurantTable, "unique_code", "varchar(20)", "YES", null, "STORED GENERATED");
		assertColumn(restaurantTable, "version", "int", "NO", "0", "");
		assertColumn(restaurantTable, "created_at", "datetime(6)", "NO", null, "");
		assertColumn(restaurantTable, "updated_at", "datetime(6)", "NO", null, "");
		assertThat(restaurantTable.get("unique_code").generationExpression().toLowerCase(Locale.ROOT))
				.contains("if(", "active", "code", "null");

		Map<String, ColumnInfo> customer = columns(schema, "customer");
		assertThat(customer).hasSize(7);
		assertColumn(customer, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(customer, "full_name", "varchar(120)", "NO", null, "");
		assertColumn(customer, "email", "varchar(160)", "YES", null, "");
		assertColumn(customer, "phone", "varchar(30)", "YES", null, "");
		assertColumn(customer, "version", "int", "NO", "0", "");
		assertColumn(customer, "created_at", "datetime(6)", "NO", null, "");
		assertColumn(customer, "updated_at", "datetime(6)", "NO", null, "");

		Map<String, ColumnInfo> reservation = columns(schema, "reservation");
		assertThat(reservation).hasSize(15);
		assertColumn(reservation, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(reservation, "code", "char(10)", "NO", null, "");
		assertColumn(reservation, "customer_id", "bigint", "NO", null, "");
		assertColumn(reservation, "reservation_date", "date", "NO", null, "");
		assertColumn(reservation, "start_time", "time", "NO", null, "");
		assertColumn(reservation, "end_time", "time", "NO", null, "");
		assertColumn(reservation, "crosses_midnight", "tinyint(1)", "NO", "0", "");
		assertColumn(reservation, "party_size", "smallint unsigned", "NO", null, "");
		assertColumn(reservation, "status", "varchar(20)", "NO", "PENDING", "");
		assertColumn(reservation, "notes", "varchar(500)", "YES", null, "");
		assertColumn(reservation, "hold_expires_at", "datetime(6)", "YES", null, "");
		assertColumn(reservation, "cancelled_at", "datetime(6)", "YES", null, "");
		assertColumn(reservation, "version", "int", "NO", "0", "");
		assertColumn(reservation, "created_at", "datetime(6)", "NO", null, "");
		assertColumn(reservation, "updated_at", "datetime(6)", "NO", null, "");

		assertThat(columns(schema, "reservation_table")).hasSize(2);
		assertColumn(columns(schema, "reservation_table"), "reservation_id", "bigint", "NO", null, "");
		assertColumn(columns(schema, "reservation_table"), "table_id", "bigint", "NO", null, "");

		Map<String, ColumnInfo> slot = columns(schema, "reservation_slot");
		assertThat(slot).hasSize(7);
		assertColumn(slot, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(slot, "reservation_id", "bigint", "NO", null, "");
		assertColumn(slot, "table_id", "bigint", "NO", null, "");
		assertColumn(slot, "slot_date", "date", "NO", null, "");
		assertColumn(slot, "slot_start", "time", "NO", null, "");
		assertColumn(slot, "released_at", "datetime(6)", "YES", null, "");
		assertColumn(slot, "active_slot", "tinyint", "YES", null, "STORED GENERATED");
		assertThat(slot.get("active_slot").generationExpression().toLowerCase(Locale.ROOT))
				.contains("if(", "released_at", "null");

		Map<String, ColumnInfo> occupancy = columns(schema, "table_occupancy");
		assertThat(occupancy).hasSize(8);
		assertColumn(occupancy, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(occupancy, "table_id", "bigint", "NO", null, "");
		assertColumn(occupancy, "reservation_id", "bigint", "YES", null, "");
		assertColumn(occupancy, "order_id", "bigint", "YES", null, "");
		assertColumn(occupancy, "seated_at", "datetime(6)", "NO", null, "");
		assertColumn(occupancy, "expected_release_at", "datetime(6)", "YES", null, "");
		assertColumn(occupancy, "released_at", "datetime(6)", "YES", null, "");
		assertColumn(occupancy, "active_table_id", "bigint", "YES", null, "STORED GENERATED");
		assertThat(occupancy.get("active_table_id").generationExpression().toLowerCase(Locale.ROOT))
				.contains("if(", "released_at", "table_id", "null");

		Map<String, ColumnInfo> openingHours = columns(schema, "opening_hours");
		assertThat(openingHours).hasSize(9);
		assertColumn(openingHours, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(openingHours, "day_of_week", "tinyint unsigned", "NO", null, "");
		assertColumn(openingHours, "opens_at", "time", "NO", null, "");
		assertColumn(openingHours, "closes_at", "time", "NO", null, "");
		assertColumn(openingHours, "crosses_midnight", "tinyint(1)", "NO", "0", "");
		assertColumn(openingHours, "active", "tinyint(1)", "NO", "1", "");
		assertColumn(openingHours, "version", "int", "NO", "0", "");
		assertColumn(openingHours, "created_at", "datetime(6)", "NO", null, "");
		assertColumn(openingHours, "updated_at", "datetime(6)", "NO", null, "");

		Map<String, ColumnInfo> idempotency = columns(schema, "idempotency_key");
		assertThat(idempotency).hasSize(10);
		assertColumn(idempotency, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(idempotency, "scope", "varchar(40)", "NO", null, "");
		assertColumn(idempotency, "key_value", "varchar(80)", "NO", null, "");
		assertColumn(idempotency, "request_hash", "char(64)", "NO", null, "");
		assertColumn(idempotency, "state", "varchar(20)", "NO", "PROCESSING", "");
		assertColumn(idempotency, "response_status", "smallint", "YES", null, "");
		assertColumn(idempotency, "response_body", "json", "YES", null, "");
		assertColumn(idempotency, "created_at", "datetime(6)", "NO", null, "");
		assertColumn(idempotency, "completed_at", "datetime(6)", "YES", null, "");
		assertColumn(idempotency, "expires_at", "datetime(6)", "NO", null, "");

		for (String table : List.of("restaurant_table", "customer", "reservation", "reservation_table",
				"reservation_slot", "table_occupancy", "opening_hours", "idempotency_key")) {
			assertThat(tableCollation(schema, table)).isEqualTo("utf8mb4_0900_ai_ci");
		}

		assertIndexes(schema, "restaurant_table", Map.of(
				"PRIMARY", new IndexInfo(true, List.of("id")),
				"uk_restaurant_table_unique_code", new IndexInfo(true, List.of("unique_code")),
				"idx_restaurant_table_zone", new IndexInfo(false, List.of("zone"))));
		assertIndexes(schema, "customer", Map.of(
				"PRIMARY", new IndexInfo(true, List.of("id")),
				"idx_customer_email", new IndexInfo(false, List.of("email")),
				"idx_customer_phone", new IndexInfo(false, List.of("phone"))));
		assertIndexes(schema, "reservation", Map.of(
				"PRIMARY", new IndexInfo(true, List.of("id")),
				"uk_reservation_code", new IndexInfo(true, List.of("code")),
				"idx_reservation_date_status", new IndexInfo(false, List.of("reservation_date", "status")),
				"idx_reservation_status_hold", new IndexInfo(false, List.of("status", "hold_expires_at")),
				"idx_reservation_customer_date", new IndexInfo(false, List.of("customer_id", "reservation_date"))));
		assertIndexes(schema, "reservation_table", Map.of(
				"PRIMARY", new IndexInfo(true, List.of("reservation_id", "table_id")),
				"fk_reservation_table_table", new IndexInfo(false, List.of("table_id"))));
		assertIndexes(schema, "reservation_slot", Map.of(
				"PRIMARY", new IndexInfo(true, List.of("id")),
				"uk_reservation_slot_active",
				new IndexInfo(true, List.of("table_id", "slot_date", "slot_start", "active_slot")),
				"idx_reservation_slot_window", new IndexInfo(false, List.of("slot_date", "table_id", "released_at")),
				"fk_reservation_slot_reservation", new IndexInfo(false, List.of("reservation_id"))));
		assertIndexes(schema, "table_occupancy", Map.of(
				"PRIMARY", new IndexInfo(true, List.of("id")),
				"uk_table_occupancy_active", new IndexInfo(true, List.of("active_table_id")),
				"idx_table_occupancy_table_released", new IndexInfo(false, List.of("table_id", "released_at")),
				"idx_table_occupancy_reservation", new IndexInfo(false, List.of("reservation_id")),
				"idx_table_occupancy_order", new IndexInfo(false, List.of("order_id"))));
		assertIndexes(schema, "opening_hours", Map.of(
				"PRIMARY", new IndexInfo(true, List.of("id")),
				"uk_opening_hours_day_opens", new IndexInfo(true, List.of("day_of_week", "opens_at"))));
		assertIndexes(schema, "idempotency_key", Map.of(
				"PRIMARY", new IndexInfo(true, List.of("id")),
				"uk_idempotency_scope_key", new IndexInfo(true, List.of("scope", "key_value")),
				"idx_idempotency_expires", new IndexInfo(false, List.of("expires_at"))));

		assertForeignKeys(schema, "reservation", Map.of(
				"fk_reservation_customer", new ForeignKeyInfo("customer", "id")));
		assertForeignKeys(schema, "reservation_table", Map.of(
				"fk_reservation_table_reservation", new ForeignKeyInfo("reservation", "id"),
				"fk_reservation_table_table", new ForeignKeyInfo("restaurant_table", "id")));
		assertForeignKeys(schema, "reservation_slot", Map.of(
				"fk_reservation_slot_reservation", new ForeignKeyInfo("reservation", "id"),
				"fk_reservation_slot_table", new ForeignKeyInfo("restaurant_table", "id")));
		assertForeignKeys(schema, "table_occupancy", Map.of(
				"fk_table_occupancy_table", new ForeignKeyInfo("restaurant_table", "id"),
				"fk_table_occupancy_reservation", new ForeignKeyInfo("reservation", "id")));

		Map<String, String> rtChecks = checks(schema, "restaurant_table");
		assertThat(rtChecks).hasSize(2);
		assertThat(rtChecks.get("chk_restaurant_table_capacity")).contains("capacity", "between1and20");
		assertThat(rtChecks.get("chk_restaurant_table_status")).contains("status", "in");

		Map<String, String> custChecks = checks(schema, "customer");
		assertThat(custChecks).hasSize(1);
		assertThat(custChecks.get("chk_customer_contact")).contains("email", "isnotnull", "orphone", "isnotnull");

		Map<String, String> resChecks = checks(schema, "reservation");
		assertThat(resChecks).hasSize(2);
		assertThat(resChecks.get("chk_reservation_crosses_midnight"))
				.contains("crosses_midnight", "+0", "end_time", "start_time");
		assertThat(resChecks.get("chk_reservation_party_size")).contains("party_size", ">0");

		Map<String, String> slotChecks = checks(schema, "reservation_slot");
		assertThat(slotChecks).hasSize(1);
		assertThat(slotChecks.get("chk_reservation_slot_minute")).contains("minute", "in0,30");

		Map<String, String> occChecks = checks(schema, "table_occupancy");
		assertThat(occChecks).hasSize(1);
		assertThat(occChecks.get("chk_table_occupancy_source"))
				.contains("reservation_id", "isnotnull", "order_id", "isnotnull");

		Map<String, String> ohChecks = checks(schema, "opening_hours");
		assertThat(ohChecks).hasSize(2);
		assertThat(ohChecks.get("chk_opening_hours_day")).contains("day_of_week", "between1and7");
		assertThat(ohChecks.get("chk_opening_hours_cross")).contains("crosses_midnight", "+0",
				"closes_at", "opens_at");

		Map<String, String> idemChecks = checks(schema, "idempotency_key");
		assertThat(idemChecks).hasSize(1);
		assertThat(idemChecks.get("chk_idempotency_state")).contains("state", "processing", "completed");

		// Sin seed: el restaurante arranca sin horarios configurados.
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM opening_hours", Integer.class)).isZero();
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM idempotency_key", Integer.class)).isZero();
	}

	@Test
	void migrationV5CreatesOrderSchema() {
		String schema = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);

		// El contenedor singleton se comparte con los tests de API; limpiamos datos
		// residuales (hijos primero) antes de asertar sobre el esquema.
		jdbcTemplate.update("DELETE FROM order_item");
		jdbcTemplate.update("UPDATE table_occupancy SET order_id = NULL WHERE order_id IS NOT NULL");
		jdbcTemplate.update("DELETE FROM orders");

		assertThat(jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM flyway_schema_history WHERE version = '5' AND success = 1", Integer.class))
				.isEqualTo(1);

		Map<String, ColumnInfo> orders = columns(schema, "orders");
		assertThat(orders).hasSize(18);
		assertColumn(orders, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(orders, "reservation_id", "bigint", "YES", null, "");
		assertColumn(orders, "table_id", "bigint", "YES", null, "");
		assertColumn(orders, "customer_id", "bigint", "YES", null, "");
		assertColumn(orders, "channel", "varchar(20)", "NO", null, "");
		assertColumn(orders, "status", "varchar(20)", "NO", "OPEN", "");
		assertColumn(orders, "opened_at", "datetime(6)", "NO", null, "");
		assertColumn(orders, "closed_at", "datetime(6)", "YES", null, "");
		assertColumn(orders, "business_date", "date", "YES", null, "");
		assertColumn(orders, "subtotal", "decimal(10,2)", "NO", "0.00", "");
		assertColumn(orders, "tax", "decimal(10,2)", "NO", "0.00", "");
		assertColumn(orders, "tip", "decimal(10,2)", "NO", "0.00", "");
		assertColumn(orders, "total", "decimal(10,2)", "NO", "0.00", "");
		assertColumn(orders, "created_by", "bigint", "NO", null, "");
		assertColumn(orders, "cancelled_at", "datetime(6)", "YES", null, "");
		assertColumn(orders, "cancel_reason", "varchar(255)", "YES", null, "");
		assertColumn(orders, "version", "int", "NO", "0", "");
		assertColumn(orders, "open_table_id", "bigint", "YES", null, "STORED GENERATED");
		assertThat(orders.get("open_table_id").generationExpression().toLowerCase(Locale.ROOT))
				.contains("if(", "status", "open", "channel", "dine_in", "table_id", "null");

		Map<String, ColumnInfo> orderItem = columns(schema, "order_item");
		assertThat(orderItem).hasSize(8);
		assertColumn(orderItem, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(orderItem, "order_id", "bigint", "NO", null, "");
		assertColumn(orderItem, "dish_id", "bigint", "NO", null, "");
		assertColumn(orderItem, "dish_name", "varchar(120)", "NO", null, "");
		assertColumn(orderItem, "unit_price", "decimal(10,2)", "NO", null, "");
		assertColumn(orderItem, "quantity", "smallint unsigned", "NO", null, "");
		assertColumn(orderItem, "line_total", "decimal(10,2)", "NO", null, "");
		assertColumn(orderItem, "notes", "varchar(255)", "YES", null, "");

		assertThat(tableCollation(schema, "orders")).isEqualTo("utf8mb4_0900_ai_ci");
		assertThat(tableCollation(schema, "order_item")).isEqualTo("utf8mb4_0900_ai_ci");

		assertIndexes(schema, "orders", Map.of(
				"PRIMARY", new IndexInfo(true, List.of("id")),
				"uk_orders_open_table", new IndexInfo(true, List.of("open_table_id")),
				"idx_orders_status_business_date", new IndexInfo(false, List.of("status", "business_date")),
				"idx_orders_reservation", new IndexInfo(false, List.of("reservation_id")),
				"idx_orders_customer", new IndexInfo(false, List.of("customer_id")),
				"idx_orders_table", new IndexInfo(false, List.of("table_id")),
				"idx_orders_created_by", new IndexInfo(false, List.of("created_by"))));
		assertIndexes(schema, "order_item", Map.of(
				"PRIMARY", new IndexInfo(true, List.of("id")),
				"idx_order_item_order", new IndexInfo(false, List.of("order_id")),
				"idx_order_item_dish", new IndexInfo(false, List.of("dish_id"))));

		assertForeignKeys(schema, "orders", Map.of(
				"fk_orders_reservation", new ForeignKeyInfo("reservation", "id"),
				"fk_orders_table", new ForeignKeyInfo("restaurant_table", "id"),
				"fk_orders_customer", new ForeignKeyInfo("customer", "id"),
				"fk_orders_created_by", new ForeignKeyInfo("users", "id")));
		assertForeignKeys(schema, "order_item", Map.of(
				"fk_order_item_order", new ForeignKeyInfo("orders", "id"),
				"fk_order_item_dish", new ForeignKeyInfo("dish", "id")));

		Map<String, String> orderChecks = checks(schema, "orders");
		assertThat(orderChecks).hasSize(5);
		assertThat(orderChecks.get("chk_orders_channel_table"))
				.contains("channel", "dine_in", "table_id", "isnotnull", "takeout", "delivery");
		assertThat(orderChecks.get("chk_orders_closed_complete"))
				.contains("status", "closed", "business_date", "isnotnull", "closed_at", "isnotnull");
		assertThat(orderChecks.get("chk_orders_cancelled_complete"))
				.contains("status", "cancelled", "cancelled_at", "isnotnull", "cancel_reason", "isnotnull");
		assertThat(orderChecks.get("chk_orders_amounts_non_negative"))
				.contains("subtotal", ">=0", "tax", ">=0", "tip", ">=0", "total", ">=0");
		assertThat(orderChecks.get("chk_orders_tip_dine_in")).contains("channel", "dine_in", "tip", "=0");

		Map<String, String> itemChecks = checks(schema, "order_item");
		assertThat(itemChecks).hasSize(1);
		assertThat(itemChecks.get("chk_order_item_quantity")).contains("quantity", ">0");

		// Sin seed: el restaurante arranca sin pedidos.
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders", Integer.class)).isZero();
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM order_item", Integer.class)).isZero();
	}

	@Test
	void migrationV6CreatesAuditLogSchema() {
		String schema = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);

		// La bitácora puede tener datos de otros tests (singleton compartido).
		jdbcTemplate.update("DELETE FROM audit_log");

		assertThat(jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM flyway_schema_history WHERE version = '6' AND success = 1", Integer.class))
				.isEqualTo(1);

		Map<String, ColumnInfo> auditLog = columns(schema, "audit_log");
		assertThat(auditLog).hasSize(9);
		assertColumn(auditLog, "id", "bigint", "NO", null, "auto_increment");
		assertColumn(auditLog, "event_at", "datetime(6)", "NO", null, "");
		assertColumn(auditLog, "actor_id", "bigint", "YES", null, "");
		assertColumn(auditLog, "actor_email", "varchar(160)", "NO", null, "");
		assertColumn(auditLog, "action", "varchar(40)", "NO", null, "");
		assertColumn(auditLog, "resource_type", "varchar(40)", "NO", null, "");
		assertColumn(auditLog, "resource_id", "varchar(64)", "YES", null, "");
		assertColumn(auditLog, "resource_version", "int", "YES", null, "");
		assertColumn(auditLog, "detail", "varchar(1000)", "YES", null, "");
		assertThat(auditLog.get("actor_email").collationName()).isEqualTo("utf8mb4_0900_ai_ci");

		assertThat(tableCollation(schema, "audit_log")).isEqualTo("utf8mb4_0900_ai_ci");

		assertIndexes(schema, "audit_log", Map.of(
				"PRIMARY", new IndexInfo(true, List.of("id")),
				"idx_audit_log_action_event", new IndexInfo(false, List.of("action", "event_at")),
				"idx_audit_log_actor_event", new IndexInfo(false, List.of("actor_email", "event_at")),
				"idx_audit_log_event", new IndexInfo(false, List.of("event_at"))));

		// Sin FK por diseño (sobrevive al borrado físico de recursos).
		assertForeignKeys(schema, "audit_log", Map.of());

		// Sin seed: la bitácora arranca vacía.
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM audit_log", Integer.class)).isZero();
	}

	private Map<String, ColumnInfo> columns(String schema, String table) {
		Map<String, ColumnInfo> columns = new LinkedHashMap<>();
		jdbcTemplate.query("""
				SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, EXTRA,
				       GENERATION_EXPRESSION, COLLATION_NAME
				FROM information_schema.COLUMNS
				WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?
				ORDER BY ORDINAL_POSITION
				""", rs -> {
			columns.put(rs.getString("COLUMN_NAME"), new ColumnInfo(
					rs.getString("COLUMN_TYPE"),
					rs.getString("IS_NULLABLE"),
					rs.getString("COLUMN_DEFAULT"),
					rs.getString("EXTRA"),
					rs.getString("GENERATION_EXPRESSION"),
					rs.getString("COLLATION_NAME")));
		}, schema, table);
		return columns;
	}

	private String tableCollation(String schema, String table) {
		return jdbcTemplate.queryForObject("""
				SELECT TABLE_COLLATION
				FROM information_schema.TABLES
				WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?
				""", String.class, schema, table);
	}

	private void assertIndexes(String schema, String table, Map<String, IndexInfo> expected) {
		Map<String, List<String>> columnsByIndex = new LinkedHashMap<>();
		Map<String, Boolean> uniqueByIndex = new LinkedHashMap<>();
		jdbcTemplate.query("""
				SELECT INDEX_NAME, NON_UNIQUE, COLUMN_NAME
				FROM information_schema.STATISTICS
				WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?
				ORDER BY INDEX_NAME, SEQ_IN_INDEX
				""", rs -> {
			String index = rs.getString("INDEX_NAME");
			columnsByIndex.computeIfAbsent(index, ignored -> new ArrayList<>()).add(rs.getString("COLUMN_NAME"));
			uniqueByIndex.put(index, rs.getInt("NON_UNIQUE") == 0);
		}, schema, table);

		assertThat(columnsByIndex).containsOnlyKeys(expected.keySet());
		expected.forEach((index, info) -> {
			assertThat(columnsByIndex.get(index)).containsExactlyElementsOf(info.columns());
			assertThat(uniqueByIndex.get(index)).isEqualTo(info.unique());
		});
	}

	private void assertForeignKeys(String schema, String table, Map<String, ForeignKeyInfo> expected) {
		Map<String, ForeignKeyInfo> actual = new LinkedHashMap<>();
		jdbcTemplate.query("""
				SELECT CONSTRAINT_NAME, COLUMN_NAME, REFERENCED_TABLE_NAME, REFERENCED_COLUMN_NAME
				FROM information_schema.KEY_COLUMN_USAGE
				WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? AND REFERENCED_TABLE_NAME IS NOT NULL
				ORDER BY CONSTRAINT_NAME, ORDINAL_POSITION
				""", rs -> {
			actual.put(rs.getString("CONSTRAINT_NAME"), new ForeignKeyInfo(
					rs.getString("REFERENCED_TABLE_NAME"),
					rs.getString("REFERENCED_COLUMN_NAME")));
		}, schema, table);

		assertThat(actual).isEqualTo(expected);
	}

	private Map<String, String> checks(String schema, String table) {
		Map<String, String> checks = new LinkedHashMap<>();
		jdbcTemplate.query("""
				SELECT tc.CONSTRAINT_NAME, cc.CHECK_CLAUSE
				FROM information_schema.TABLE_CONSTRAINTS tc
				JOIN information_schema.CHECK_CONSTRAINTS cc
					ON cc.CONSTRAINT_SCHEMA = tc.CONSTRAINT_SCHEMA
					AND cc.CONSTRAINT_NAME = tc.CONSTRAINT_NAME
				WHERE tc.TABLE_SCHEMA = ? AND tc.TABLE_NAME = ? AND tc.CONSTRAINT_TYPE = 'CHECK'
				""", rs -> {
			checks.put(rs.getString("CONSTRAINT_NAME"), normalizeCheck(rs.getString("CHECK_CLAUSE")));
		}, schema, table);
		return checks;
	}

	private static String normalizeCheck(String clause) {
		return clause.toLowerCase(Locale.ROOT)
				.replace("`", "")
				.replace("(", "")
				.replace(")", "")
				.replaceAll("\\s+", "");
	}

	private static void assertColumn(Map<String, ColumnInfo> columns, String name, String type, String nullable,
			String defaultValue, String extra) {
		assertThat(columns).containsKey(name);
		ColumnInfo column = columns.get(name);
		assertThat(column.type()).isEqualTo(type);
		assertThat(column.nullable()).isEqualTo(nullable);
		assertThat(column.defaultValue()).isEqualTo(defaultValue);
		if (extra.isEmpty()) {
			assertThat(column.extra()).doesNotContain("auto_increment", "GENERATED");
		} else {
			assertThat(column.extra()).containsIgnoringCase(extra);
		}
	}

	private record ColumnInfo(String type, String nullable, String defaultValue, String extra,
			String generationExpression, String collationName) {
	}

	private record IndexInfo(boolean unique, List<String> columns) {
	}

	private record ForeignKeyInfo(String table, String column) {
	}
}
