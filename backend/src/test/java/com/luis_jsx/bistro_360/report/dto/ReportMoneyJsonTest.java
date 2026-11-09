package com.luis_jsx.bistro_360.report.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

/**
 * Contrato de serialización de dinero de los reportes: importes como string
 * decimal con 2 dígitos, tasas con 4, fechas ISO local (patrón
 * `DishPriceJsonTest`; el redondeo lo hace el servicio con `setScale`).
 */
class ReportMoneyJsonTest {

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Test
	void revenueSerializesMoneyAsStringsAndSeriesPeriod() {
		RevenueResponse response = new RevenueResponse(
				java.time.LocalDate.of(2026, 10, 1), java.time.LocalDate.of(2026, 10, 3), "DAY", "DOP",
				new BigDecimal("1658.00"), new BigDecimal("100.00"), new BigDecimal("1758.00"),
				List.of(new RevenueSeriesRow("2026-10-01", new BigDecimal("809.00"),
						new BigDecimal("100.00"), new BigDecimal("909.00"))));

		String json = objectMapper.writeValueAsString(response);

		assertThat(json).contains("\"salesTotal\":\"1658.00\"")
				.contains("\"tipsTotal\":\"100.00\"")
				.contains("\"total\":\"1758.00\"")
				.contains("\"sales\":\"809.00\"")
				.contains("\"period\":\"2026-10-01\"")
				.contains("\"from\":\"2026-10-01\"");
	}

	@Test
	void reservationsSerializesRateWithFourDecimals() {
		ReservationsReportResponse response = new ReservationsReportResponse(
				java.time.LocalDate.of(2026, 10, 1), java.time.LocalDate.of(2026, 10, 31), "DAY",
				List.of(new ReservationsSeriesRow("2026-10-01", 5L, 1L, 2L, 2L, 0L, 1L)), 5L,
				new BigDecimal("0.2000"));

		String json = objectMapper.writeValueAsString(response);

		assertThat(json).contains("\"noShowRate\":\"0.2000\"")
				.contains("\"total\":5");
	}

	@Test
	void summarySerializesTicketWithTwoDecimals() {
		SummaryResponse response = new SummaryResponse(
				java.time.LocalDate.of(2026, 10, 1), java.time.LocalDate.of(2026, 10, 31), "DOP",
				new BigDecimal("1658.00"), new BigDecimal("100.00"), 3L, new BigDecimal("586.00"),
				6L, 1L, 2L, 1L);

		String json = objectMapper.writeValueAsString(response);

		assertThat(json).contains("\"averageTicket\":\"586.00\"")
				.contains("\"totalOrders\":3")
				.contains("\"reservationsCreated\":6");
	}

	@Test
	void occupancySerializesNullAverageAndCounts() {
		OccupancyResponse empty = new OccupancyResponse(
				java.time.LocalDate.of(2026, 10, 1), java.time.LocalDate.of(2026, 10, 31),
				0L, 0L, 0L, 0L, null);

		String json = objectMapper.writeValueAsString(empty);

		assertThat(json).contains("\"averageDurationMinutes\":null")
				.contains("\"occupancyCount\":0")
				.contains("\"walkInOccupancies\":0");

		OccupancyResponse filled = new OccupancyResponse(
				java.time.LocalDate.of(2026, 10, 1), java.time.LocalDate.of(2026, 10, 31),
				3L, 3L, 2L, 1L, 75);

		assertThat(objectMapper.writeValueAsString(filled)).contains("\"averageDurationMinutes\":75");
	}

	@Test
	void topDishesSerializesLocaleDatesAndQuantity() {
		TopDishesResponse response = new TopDishesResponse(
				java.time.LocalDate.of(2026, 10, 1), java.time.LocalDate.of(2026, 10, 31), "DAY", 10, "DOP",
				List.of(new TopDishItem(7L, "Ropa Vieja", 12)));

		String json = objectMapper.writeValueAsString(response);

		assertThat(json).contains("\"to\":\"2026-10-31\"")
				.contains("\"currency\":\"DOP\"")
				.contains("\"soldQuantity\":12");
	}
}
