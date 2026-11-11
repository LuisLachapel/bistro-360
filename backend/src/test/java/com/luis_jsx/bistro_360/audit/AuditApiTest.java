package com.luis_jsx.bistro_360.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.luis_jsx.bistro_360.auth.AbstractAuthApiTest;
import com.luis_jsx.bistro_360.audit.application.AuditPurgeService;

/**
 * Fase 7, tasks 3.5/3.6: bitácora de login + escrituras admin, lectura
 * ADMIN-only paginada, exclusión del dominio operacional, retención/purga.
 */
class AuditApiTest extends AbstractAuthApiTest {

	private static final String AUDIT_URL = "/api/v1/admin/audit";

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Autowired
	AuditPurgeService auditPurgeService;

	@BeforeEach
	void resetAuditData() {
		jdbcTemplate.update("DELETE FROM audit_log");
	}

	@Test
	void successfulLoginIsAuditedWithoutSensitiveData() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login").contentType(JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(ADMIN_EMAIL, ADMIN_PASSWORD)))
				.andExpect(status().isOk());

		Map<String, Object> entry = jdbcTemplate.queryForMap("""
				SELECT action, actor_id, actor_email, resource_type, resource_id, detail
				FROM audit_log
				""");
		assertThat(entry.get("action")).isEqualTo("LOGIN");
		assertThat(entry.get("resource_type")).isEqualTo("USER");
		assertThat(((Number) entry.get("actor_id")).longValue()).isEqualTo(admin.getId());
		assertThat(entry.get("actor_email")).isEqualTo(ADMIN_EMAIL);
		assertThat((String) entry.get("detail")).contains("roles=ADMIN");
		// Ningún dato sensible: el esquema no tiene columnas de password/token.
		Integer sensitiveColumns = jdbcTemplate.queryForObject("""
				SELECT COUNT(*) FROM information_schema.COLUMNS
				WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'audit_log'
				  AND (COLUMN_NAME LIKE '%password%' OR COLUMN_NAME LIKE '%token%')
				""", Integer.class);
		assertThat(sensitiveColumns).isZero();
	}

	@Test
	void failedLoginIsNotAudited() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login").contentType(JSON)
						.content("""
								{"email":"%s","password":"wrong-password"}
								""".formatted(ADMIN_EMAIL)))
				.andExpect(status().isUnauthorized());

		Integer auditRows = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM audit_log", Integer.class);
		assertThat(auditRows).isZero();
	}

	@Test
	void adminWriteIsAuditedWithActorAndVersion() throws Exception {
		String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);
		Integer loginsBefore = countActions("LOGIN");

		mockMvc.perform(post("/api/v1/admin/users")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("""
								{"email":"washer@bistro360.local","password":"Host12345","fullName":"Washer",
								 "roles":["HOST"]}
								"""))
				.andExpect(status().isCreated());

		Map<String, Object> entry = jdbcTemplate.queryForMap("""
				SELECT actor_email, resource_type, resource_version, detail
				FROM audit_log
				WHERE action = 'USER_CREATE'
				""");
		assertThat(entry.get("actor_email")).isEqualTo(ADMIN_EMAIL);
		assertThat(entry.get("resource_type")).isEqualTo("USER");
		assertThat(((Number) entry.get("resource_version")).intValue()).isZero();
		assertThat((String) entry.get("detail")).contains("roles=HOST");

		// El LOGIN inicial ya está en loginsBefore; crear usuario no agrega
		// entradas de LOGIN (el dominio operacional no se audita aquí).
		assertThat(countActions("LOGIN")).isEqualTo(loginsBefore);

		// Deshabilitación lógica (DELETE /admin/users/{id}).
		mockMvc.perform(delete("/api/v1/admin/users/" + jsonId(token, "washer@bistro360.local"))
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());
		assertThat(countActions("USER_DISABLE")).isEqualTo(1);
	}

	@Test
	void rollbackedAdminWriteDoesNotAudit() throws Exception {
		String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);
		Long userId = jsonId(token, ADMIN_EMAIL);

		// Versión obsoleta: 409 antes de guardar ninguna cosa.
		mockMvc.perform(put("/api/v1/admin/users/" + userId + "/roles")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("""
								{"roles":["HOST"],"version":999}
								"""))
				.andExpect(status().isConflict());

		assertThat(countActions("USER_ROLES_SET")).isZero();
	}

	@Test
	void operationalDomainIsNotAudited() throws Exception {
		String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);
		mockMvc.perform(post("/api/v1/admin/users")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("""
								{"email":"hostx@bistro360.local","password":"Host12345","fullName":"Host X",
								 "roles":["HOST"]}
								"""))
				.andExpect(status().isCreated());

		Integer operationalEvents = jdbcTemplate.queryForObject("""
				SELECT COUNT(*) FROM audit_log
				WHERE resource_type IN ('RESERVATION', 'ORDER', 'TABLE', 'SLOT', 'OCCUPANCY', 'CUSTOMER')
				""", Integer.class);
		assertThat(operationalEvents).isZero();
	}

	@Test
	void auditIsAdminOnly() throws Exception {
		String adminToken = login(ADMIN_EMAIL, ADMIN_PASSWORD);

		// 401 sin token.
		mockMvc.perform(get(AUDIT_URL)).andExpect(status().isUnauthorized());

		// 403 con MANAGER.
		createUser("manager@bistro360.local", "Manager12345", "Manager", "MANAGER");
		String managerToken = login("manager@bistro360.local", "Manager12345");
		mockMvc.perform(get(AUDIT_URL).header("Authorization", "Bearer " + managerToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		// 200 con ADMIN.
		mockMvc.perform(get(AUDIT_URL).header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.page").value(0));
	}

	@Test
	void auditListIsPaginatedFilteredAndSortedDesc() throws Exception {
		String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);
		mockMvc.perform(post("/api/v1/auth/login").contentType(JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(ADMIN_EMAIL, ADMIN_PASSWORD)))
				.andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/admin/users")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("""
								{"email":"hosty@bistro360.local","password":"Host12345","fullName":"Host Y",
								 "roles":["HOST"]}
								"""))
				.andExpect(status().isCreated());

		// Página más reciente primero con tamaño 2: LOGIN (último) y USER_CREATE.
		mockMvc.perform(get(AUDIT_URL + "?page=0&size=2").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.content[0].action").value("USER_CREATE"))
				.andExpect(jsonPath("$.content[1].action").value("LOGIN"))
				.andExpect(jsonPath("$.content[0].eventAt").exists())
				.andExpect(jsonPath("$.content[0].resourceType").value("USER"));

		// Filtro por acción: solo LOGIN.
		mockMvc.perform(get(AUDIT_URL + "?action=LOGIN").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.content[?(@.action == 'LOGIN')]").exists());

		// Filtro por actor.
		mockMvc.perform(get(AUDIT_URL + "?actorEmail=hosty@bistro360.local")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0));

		// Rango vacío con fechas ISO UTC.
		mockMvc.perform(get(AUDIT_URL + "?from=2020-01-01T00:00:00Z&to=2020-01-02T00:00:00Z")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void auditMutationsAreMethodNotAllowed() throws Exception {
		String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);
		assertThat(countActions("LOGIN")).isEqualTo(1);

		mockMvc.perform(post(AUDIT_URL)
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{}"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));

		mockMvc.perform(delete(AUDIT_URL).header("Authorization", "Bearer " + token))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));

		// PATCH/PUT también (no es un recurso de mutación).
		mockMvc.perform(patch(AUDIT_URL).header("Authorization", "Bearer " + token))
				.andExpect(status().isMethodNotAllowed());

		Integer auditRows = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM audit_log", Integer.class);
		assertThat(auditRows).isEqualTo(1);
	}

	@Test
	void purgeRemovesExpiredEntriesAndKeepsRecent() {
		jdbcTemplate.update("""
				INSERT INTO audit_log (event_at, actor_email, action, resource_type)
				VALUES (?, 'purgeme@bistro360.local', 'LOGIN', 'USER')
				""", LocalDateTime.now().minusDays(200));
		jdbcTemplate.update("""
				INSERT INTO audit_log (event_at, actor_email, action, resource_type)
				VALUES (UTC_TIMESTAMP(6), 'recent@bistro360.local', 'LOGIN', 'USER')
				""");

		auditPurgeService.purge();

		Integer oldEntries = jdbcTemplate.queryForObject("""
				SELECT COUNT(*) FROM audit_log WHERE actor_email = 'purgeme@bistro360.local'
				""", Integer.class);
		Integer recentEntries = jdbcTemplate.queryForObject("""
				SELECT COUNT(*) FROM audit_log WHERE actor_email = 'recent@bistro360.local'
				""", Integer.class);
		assertThat(oldEntries).isZero();
		assertThat(recentEntries).isEqualTo(1);
	}

	private Integer countActions(String action) {
		return jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM audit_log WHERE action = ?", Integer.class, action);
	}

	private Long jsonId(String token, String email) throws Exception {
		MvcResult result = mockMvc.perform(get("/api/v1/admin/users?q=" + email + "&size=1")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn();
		List<Map<String, Object>> content = JsonPath.read(result.getResponse().getContentAsString(),
				"$.content");
		assertThat(content).isNotEmpty();
		return ((Number) content.get(0).get("id")).longValue();
	}
}
