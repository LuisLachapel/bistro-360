package com.luis_jsx.bistro_360.menu;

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
}
