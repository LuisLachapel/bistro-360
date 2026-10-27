package com.luis_jsx.bistro_360.schema;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.luis_jsx.bistro_360.AbstractIntegrationTest;

@SpringBootTest
class SchemaMigrationTest extends AbstractIntegrationTest {

	@Autowired
	JdbcTemplate jdbcTemplate;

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
