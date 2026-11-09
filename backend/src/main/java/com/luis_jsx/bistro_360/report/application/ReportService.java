package com.luis_jsx.bistro_360.report.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfig;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfigRepository;
import com.luis_jsx.bistro_360.report.domain.OccupancyStatsRow;
import com.luis_jsx.bistro_360.report.domain.ReportOccupancyRepository;
import com.luis_jsx.bistro_360.report.domain.ReportOrderRepository;
import com.luis_jsx.bistro_360.report.domain.ReportPeriod;
import com.luis_jsx.bistro_360.report.domain.ReportReservationRepository;
import com.luis_jsx.bistro_360.report.domain.ReservationPeriodRow;
import com.luis_jsx.bistro_360.report.domain.ReservationTotalsRow;
import com.luis_jsx.bistro_360.report.domain.RevenuePeriodRow;
import com.luis_jsx.bistro_360.report.domain.SalesTotalsRow;
import com.luis_jsx.bistro_360.report.domain.TopDishRow;
import com.luis_jsx.bistro_360.report.dto.OccupancyResponse;
import com.luis_jsx.bistro_360.report.dto.ReservationsReportResponse;
import com.luis_jsx.bistro_360.report.dto.ReservationsSeriesRow;
import com.luis_jsx.bistro_360.report.dto.RevenueResponse;
import com.luis_jsx.bistro_360.report.dto.RevenueSeriesRow;
import com.luis_jsx.bistro_360.report.dto.SummaryResponse;
import com.luis_jsx.bistro_360.report.dto.TopDishItem;
import com.luis_jsx.bistro_360.report.dto.TopDishesResponse;

/**
 * Reglas de agregación de los reportes de solo lectura (Fase 6). Toda la
 * suma/cuento queda en MySQL y la serie continua se rellena en Java
 * (design §4): el servicio genera el esqueleto de períodos del rango y
 * superpone las filas del motor. Contratos deterministas: coincidir con
 * `"0.00"` / `"0.0000"` cuando no hubo datos y `null` en promedios sin base;
 * y un rango totalmente vacío devuelve la lista/serie vacía.
 */
@Service
public class ReportService {

	private static final int MONEY_SCALE = 2;
	private static final int RATE_SCALE = 4;
	private static final int MIN_LIMIT = 1;
	private static final int MAX_LIMIT = 100;

	private final ReportOrderRepository orderReportRepository;
	private final ReportReservationRepository reservationReportRepository;
	private final ReportOccupancyRepository occupancyReportRepository;
	private final RestaurantConfigRepository configRepository;

	public ReportService(ReportOrderRepository orderReportRepository,
			ReportReservationRepository reservationReportRepository,
			ReportOccupancyRepository occupancyReportRepository,
			RestaurantConfigRepository configRepository) {
		this.orderReportRepository = orderReportRepository;
		this.reservationReportRepository = reservationReportRepository;
		this.occupancyReportRepository = occupancyReportRepository;
		this.configRepository = configRepository;
	}

	// --- Ventas y propinas por período ---

	@Transactional(readOnly = true)
	public RevenueResponse revenue(LocalDate from, LocalDate to, String groupBy) {
		validateRange(from, to);
		ReportPeriod period = parseGroupBy(groupBy);
		List<RevenuePeriodRow> rows = orderReportRepository.revenueByPeriod(from, to, period);
		List<RevenueSeriesRow> series = rows.isEmpty()
				? List.of()
				: fillRevenueSeries(from, to, period, rows);
		SalesTotalsRow totals = orderReportRepository.revenueTotals(from, to);
		return new RevenueResponse(from, to, period.name(), config().getCurrency(),
				money(totals.salesTotal()), money(totals.tipsTotal()), money(totals.total()), series);
	}

	private List<RevenueSeriesRow> fillRevenueSeries(LocalDate from, LocalDate to, ReportPeriod groupBy,
			List<RevenuePeriodRow> rows) {
		Map<LocalDate, RevenuePeriodRow> byPeriod = new HashMap<>();
		for (RevenuePeriodRow row : rows) {
			byPeriod.put(row.periodStart(), row);
		}
		List<RevenueSeriesRow> series = new ArrayList<>();
		for (LocalDate start = groupBy.firstPeriodStart(from); !start.isAfter(groupBy.lastPeriodStart(to));
				start = groupBy.next(start)) {
			RevenuePeriodRow row = byPeriod.get(start);
			if (row == null) {
				series.add(new RevenueSeriesRow(groupBy.labelOf(start), zeroMoney(), zeroMoney(), zeroMoney()));
			} else {
				series.add(new RevenueSeriesRow(groupBy.labelOf(start),
						money(row.sales()), money(row.tips()), money(row.total())));
			}
		}
		return series;
	}

	// --- Top de platos ---

	@Transactional(readOnly = true)
	public TopDishesResponse topDishes(LocalDate from, LocalDate to, String groupBy, Integer limit) {
		validateRange(from, to);
		ReportPeriod period = parseGroupBy(groupBy);
		if (limit == null || limit < MIN_LIMIT || limit > MAX_LIMIT) {
			throw new ReportInvalidRequestException("limit", "limit must be between 1 and 100");
		}
		List<TopDishRow> rows = orderReportRepository.topDishes(from, to, limit);
		List<TopDishItem> items = rows.stream()
				.map(row -> new TopDishItem(row.dishId(), row.dishName(), (int) row.soldQuantity()))
				.toList();
		return new TopDishesResponse(from, to, period.name(), limit, config().getCurrency(), items);
	}

	// --- Resumen ---

	@Transactional(readOnly = true)
	public SummaryResponse summary(LocalDate from, LocalDate to, String groupBy) {
		validateRange(from, to);
		parseGroupBy(groupBy); // validates groupBy is DAY, WEEK, or MONTH (but not used for summary grouping)
		SalesTotalsRow sales = orderReportRepository.revenueTotals(from, to);
		ReservationTotalsRow reservations = reservationReportRepository.totals(from, to);
		// Ticket con propina incluida; con 0 pedidos no existe la división ("0.00").
		BigDecimal averageTicket = sales.orderCount() == 0
				? zeroMoney()
				: money(sales.total().divide(BigDecimal.valueOf(sales.orderCount()), MONEY_SCALE,
						RoundingMode.HALF_UP));
		return new SummaryResponse(from, to, config().getCurrency(),
				money(sales.salesTotal()), money(sales.tipsTotal()), sales.orderCount(), averageTicket,
				reservations.created(), reservations.noShow(), reservations.cancelled(), reservations.completed());
	}

	// --- Ocupación ---

	@Transactional(readOnly = true)
	public OccupancyResponse occupancy(LocalDate from, LocalDate to, String groupBy) {
		validateRange(from, to);
		parseGroupBy(groupBy); // validates groupBy is DAY, WEEK, or MONTH (occupancy doesn't group by period, just validates)
		ZoneId zone = ZoneId.of(config().getTimezone());
		LocalDateTime fromInclusive = from.atStartOfDay(zone).toInstant().atZone(ZoneOffset.UTC).toLocalDateTime();
		LocalDateTime toExclusive = to.plusDays(1).atStartOfDay(zone).toInstant()
				.atZone(ZoneOffset.UTC).toLocalDateTime();
		OccupancyStatsRow stats = occupancyReportRepository.stats(fromInclusive, toExclusive);
		Integer averageDurationMinutes = stats.averageSeconds() == null
				? null
				: stats.averageSeconds()
						.divide(BigDecimal.valueOf(60), 0, RoundingMode.DOWN)
						.intValue();
		return new OccupancyResponse(from, to, stats.occupancyCount(), stats.uniqueTables(),
				stats.reservationOccupancies(), stats.walkInOccupancies(), averageDurationMinutes);
	}

	// --- Resumen ---

	@Transactional(readOnly = true)
	public ReservationsReportResponse reservations(LocalDate from, LocalDate to, String groupBy) {
		validateRange(from, to);
		ReportPeriod period = parseGroupBy(groupBy);
		List<ReservationPeriodRow> rows = reservationReportRepository.countsByPeriod(from, to, period);
		List<ReservationsSeriesRow> series = rows.isEmpty()
				? List.of()
				: fillReservationSeries(from, to, period, rows);
		long noShow = rows.stream().mapToLong(ReservationPeriodRow::noShow).sum();
		long total = rows.stream().mapToLong(ReservationPeriodRow::created).sum();
		// Con cero reservas la tasa no se divide: "0.0000".
		BigDecimal noShowRate = total == 0
				? BigDecimal.ZERO.setScale(RATE_SCALE)
				: noShowRate(noShow, total);
		return new ReservationsReportResponse(from, to, period.name(), series, total, noShowRate);
	}

	private List<ReservationsSeriesRow> fillReservationSeries(LocalDate from, LocalDate to, ReportPeriod groupBy,
			List<ReservationPeriodRow> rows) {
		Map<LocalDate, ReservationPeriodRow> byPeriod = new HashMap<>();
		for (ReservationPeriodRow row : rows) {
			byPeriod.put(row.periodStart(), row);
		}
		List<ReservationsSeriesRow> series = new ArrayList<>();
		for (LocalDate start = groupBy.firstPeriodStart(from); !start.isAfter(groupBy.lastPeriodStart(to));
				start = groupBy.next(start)) {
			ReservationPeriodRow row = byPeriod.get(start);
			if (row == null) {
				series.add(new ReservationsSeriesRow(groupBy.labelOf(start), 0L, 0L, 0L, 0L, 0L, 0L));
			} else {
				series.add(new ReservationsSeriesRow(groupBy.labelOf(start), row.created(), row.noShow(),
						row.cancelled(), row.seated(), row.confirmed(), row.completed()));
			}
		}
		return series;
	}

	private BigDecimal noShowRate(long noShow, long total) {
		return new BigDecimal(noShow).divide(new BigDecimal(total), RATE_SCALE, RoundingMode.HALF_UP)
				.setScale(RATE_SCALE);
	}

	// --- Parámetros ----

	private void validateRange(LocalDate from, LocalDate to) {
		if (from.isAfter(to)) {
			// `from` es siempre el campo causante de un rango invertido.
			throw new ReportInvalidRequestException("from", "from must be earlier than or equal to to");
		}
	}

	private ReportPeriod parseGroupBy(String raw) {
		try {
			return ReportPeriod.valueOf(raw.trim().toUpperCase(java.util.Locale.ROOT));
		} catch (IllegalArgumentException | NullPointerException ex) {
			throw new ReportInvalidRequestException("groupBy", "groupBy must be DAY, WEEK or MONTH");
		}
	}

	private RestaurantConfig config() {
		return configRepository.findAll().iterator().next();
	}

	private BigDecimal money(BigDecimal value) {
		return (value == null ? BigDecimal.ZERO : value).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
	}

	private BigDecimal zeroMoney() {
		return BigDecimal.ZERO.setScale(MONEY_SCALE);
	}
}
