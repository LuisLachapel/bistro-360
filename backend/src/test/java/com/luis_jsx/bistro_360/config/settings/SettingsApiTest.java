package com.luis_jsx.bistro_360.config.settings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.config.settings.application.SettingsConflictException;
import com.luis_jsx.bistro_360.config.settings.application.SettingsNotFoundException;

import jakarta.persistence.EntityManager;

@SpringBootTest
@AutoConfigureMockMvc
class SettingsApiTest extends AbstractIntegrationTest {

	private static final MediaType JSON = MediaType.APPLICATION_JSON;
	private static final Instant BASE_INSTANT = Instant.parse("2026-10-22T12:00:00Z");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Autowired
	EntityManager entityManager;

	@Autowired
	MutableClock clock;

	@BeforeEach
	void resetSettings() {
		jdbcTemplate.update("""
				UPDATE restaurant_config
				SET timezone = 'America/Santo_Domingo',
				    currency = 'DOP',
				    slot_minutes = 30,
				    meal_duration_minutes = 90,
				    reservation_hold_minutes = 15,
				    cancellation_window_hours = 24,
				    tax_rate = 0.1800,
				    tip_rate = 0.1000,
				    updated_at = '2020-01-01 00:00:00.000000',
				    version = 0
				WHERE id = 1
				""");
		entityManager.clear();
		clock.reset(BASE_INSTANT);
	}

	@Test
	void getReturnsSettingsForAdminAndManager() throws Exception {
		mockMvc.perform(get("/api/v1/admin/settings")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.timezone").value("America/Santo_Domingo"))
				.andExpect(jsonPath("$.currency").value("DOP"))
				.andExpect(jsonPath("$.slotMinutes").value(30))
				.andExpect(jsonPath("$.mealDurationMinutes").value(90))
				.andExpect(jsonPath("$.reservationHoldMinutes").value(15))
				.andExpect(jsonPath("$.cancellationWindowHours").value(24))
				.andExpect(jsonPath("$.taxRate").value("0.1800"))
				.andExpect(jsonPath("$.tipRate").value("0.1000"))
				.andExpect(jsonPath("$.version").value(0))
				.andExpect(jsonPath("$.updatedAt").isString());

		mockMvc.perform(get("/api/v1/admin/settings")
						.with(user("manager").roles("MANAGER")))
				.andExpect(status().isOk());
	}

	@Test
	void securityProtectsSettingsByRoleAndAuthentication() throws Exception {
		mockMvc.perform(get("/api/v1/admin/settings"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

		mockMvc.perform(get("/api/v1/admin/settings")
						.with(user("waiter").roles("WAITER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		mockMvc.perform(put("/api/v1/admin/settings")
						.with(user("manager").roles("MANAGER"))
						.contentType(JSON)
						.content(body(0)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		mockMvc.perform(put("/api/v1/admin/settings")
						.contentType(JSON)
						.content(body(0)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void putUpdatesVersionAndAdvancesUpdatedAtOnEveryAcceptedUpdate() throws Exception {
		clock.advance(Duration.ofMinutes(1));
		MvcResult first = adminPut(body(0))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.version").value(1))
				.andExpect(jsonPath("$.updatedAt").value("2026-10-22T12:01:00Z"))
				.andExpect(jsonPath("$.taxRate").value("0.1800"))
				.andReturn();

		String rawJson = first.getResponse().getContentAsString();
		assertThat(rawJson)
				.contains("\"taxRate\":\"0.1800\"")
				.contains("\"tipRate\":\"0.1000\"")
				.doesNotContain("\"taxRate\":0.18");

		clock.advance(Duration.ofMinutes(2));
		adminPut(body(1))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.version").value(2))
				.andExpect(jsonPath("$.updatedAt").value("2026-10-22T12:03:00Z"));
	}

	@Test
	void putNormalizesCurrencyAndIgnoresReadOnlyFields() throws Exception {
		String request = body("America/Santo_Domingo", " dop ", 30, 90, 15, 24, "0.1800", "0.1000", 0)
				.replace("\"version\":0", "\"id\":2,\"updatedAt\":\"2000-01-01T00:00:00Z\",\"version\":0");

		adminPut(request)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.currency").value("DOP"))
				.andExpect(jsonPath("$.updatedAt").value("2026-10-22T12:00:00Z"));
	}

	@Test
	void putAcceptsLowercaseIsoCurrencyAndRejectsUnknownTimezone() throws Exception {
		adminPut(body("America/Santo_Domingo", "usd", 30, 90, 15, 24, "0.1800", "0.1000", 0))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.currency").value("USD"));

		adminPut(body("America/Not_A_Zone", "DOP", 30, 90, 15, 24, "0.1800", "0.1000", 1))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[*].field", hasItems("timezone")));
	}

	@Test
	void putRejectsMissingRequiredFields() throws Exception {
		adminPut("{}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[*].field", hasItems(
						"timezone", "currency", "slotMinutes", "mealDurationMinutes", "reservationHoldMinutes",
						"cancellationWindowHours", "taxRate", "tipRate", "version")));
	}

	@Test
	void putRejectsInvalidTimezoneCurrencyDurationsAndRates() throws Exception {
		adminPut(body("+03:00", "DOP", 30, 90, 15, 24, "0.1800", "0.1000", 0))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[*].field", hasItems("timezone")));

		adminPut(body("America/Santo_Domingo", "ZZZ", 30, 90, 15, 24, "0.1800", "0.1000", 0))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[*].field", hasItems("currency")));

		adminPut(body("America/Santo_Domingo", "XXX", 30, 90, 15, 24, "0.1800", "0.1000", 0))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[*].field", hasItems("currency")));

		adminPut(body("America/Santo_Domingo", "XTS", 30, 90, 15, 24, "0.1800", "0.1000", 0))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[*].field", hasItems("currency")));

		adminPut(body("America/Santo_Domingo", "DOP", 0, 32768, -1, -1, "0.1800", "0.1000", 0))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[*].field", hasItems(
						"slotMinutes", "mealDurationMinutes", "reservationHoldMinutes", "cancellationWindowHours")));

		adminPut(body("America/Santo_Domingo", "DOP", 30, 90, 15, 24, "0.12345", "1.0001", 0))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[*].field", hasItems("taxRate", "tipRate")));
	}

	@Test
	void putRejectsNumericRateTokens() throws Exception {
		String numericRate = body(0).replace("\"taxRate\": \"0.1800\"", "\"taxRate\": 0.18");

		adminPut(numericRate)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void putRejectsStaleVersionWithoutCategoryCode() throws Exception {
		adminPut(body(99))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("SETTINGS_VERSION_CONFLICT"))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("CATEGORY_VERSION_CONFLICT"))));

		mockMvc.perform(get("/api/v1/admin/settings")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.version").value(0))
				.andExpect(jsonPath("$.timezone").value("America/Santo_Domingo"));
	}

	@Test
	void concurrentUpdatesWithSameVersionAllowOnlyOneWinner() throws Exception {
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<Integer> first = executor.submit(() -> statusAfterLatch(start));
			Future<Integer> second = executor.submit(() -> statusAfterLatch(start));
			start.countDown();

			assertThat(List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)))
					.containsExactlyInAnyOrder(200, 409);
		} finally {
			executor.shutdownNow();
		}

		mockMvc.perform(get("/api/v1/admin/settings")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.version").value(1));
	}

	@Test
	void methodAndMediaTypeErrorsUseProblemDetails() throws Exception {
		mockMvc.perform(post("/api/v1/admin/settings")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));

		mockMvc.perform(delete("/api/v1/admin/settings")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));

		mockMvc.perform(put("/api/v1/admin/settings")
						.with(user("admin").roles("ADMIN"))
						.contentType(MediaType.TEXT_PLAIN)
						.content("{}"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
	}

	@Test
	void responseDoesNotExposeSecrets() throws Exception {
		mockMvc.perform(get("/api/v1/admin/settings")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("password"))))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("secret"))))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("token"))));
	}

	@Test
	void settingsErrorHandlersUseSpecificCodesAndInstance() throws Exception {
		mockMvc.perform(get("/api/v1/test/settings-conflict")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("SETTINGS_CONFLICT"))
				.andExpect(jsonPath("$.instance").value("/api/v1/test/settings-conflict"));

		mockMvc.perform(get("/api/v1/test/settings-not-found")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("SETTINGS_NOT_FOUND"))
				.andExpect(jsonPath("$.instance").value("/api/v1/test/settings-not-found"));
	}

	private ResultActions adminPut(String body) throws Exception {
		return mockMvc.perform(put("/api/v1/admin/settings")
				.with(user("admin").roles("ADMIN"))
				.contentType(JSON)
				.content(body));
	}

	private int statusAfterLatch(CountDownLatch start) throws Exception {
		start.await();
		return adminPut(body(0)).andReturn().getResponse().getStatus();
	}

	private static String body(int version) {
		return body("America/Santo_Domingo", "DOP", 30, 90, 15, 24, "0.1800", "0.1000", version);
	}

	private static String body(String timezone, String currency, int slotMinutes, int mealDurationMinutes,
			int reservationHoldMinutes, int cancellationWindowHours, String taxRate, String tipRate, int version) {
		return """
				{
				  "timezone": "%s",
				  "currency": "%s",
				  "slotMinutes": %d,
				  "mealDurationMinutes": %d,
				  "reservationHoldMinutes": %d,
				  "cancellationWindowHours": %d,
				  "taxRate": "%s",
				  "tipRate": "%s",
				  "version": %d
				}
				""".formatted(timezone, currency, slotMinutes, mealDurationMinutes, reservationHoldMinutes,
				cancellationWindowHours, taxRate, tipRate, version);
	}

	@TestConfiguration
	static class SettingsTestConfig {

		@Bean
		@Primary
		MutableClock mutableClock() {
			return new MutableClock(BASE_INSTANT);
		}

		@Bean
		SettingsFailureController settingsFailureController() {
			return new SettingsFailureController();
		}
	}

	@RestController
	static class SettingsFailureController {

		@GetMapping("/api/v1/test/settings-conflict")
		void conflict() {
			throw new SettingsConflictException();
		}

		@GetMapping("/api/v1/test/settings-not-found")
		void notFound() {
			throw new SettingsNotFoundException();
		}
	}

	static final class MutableClock extends Clock {

		private final AtomicReference<Instant> instant;

		MutableClock(Instant initial) {
			this.instant = new AtomicReference<>(initial);
		}

		void reset(Instant value) {
			instant.set(value);
		}

		void advance(Duration duration) {
			instant.updateAndGet(current -> current.plus(duration));
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return instant.get();
		}
	}
}
