package com.luis_jsx.bistro_360.report.domain;

import java.time.LocalDate;
import java.util.List;

/** Repos de solo lectura sobre `reservation` (agregados por `reservation_date`). */
public interface ReportReservationRepository {

	List<ReservationPeriodRow> countsByPeriod(LocalDate from, LocalDate to, ReportPeriod period);

	ReservationTotalsRow totals(LocalDate from, LocalDate to);
}
