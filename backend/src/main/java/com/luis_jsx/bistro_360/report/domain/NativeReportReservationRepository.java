package com.luis_jsx.bistro_360.report.domain;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;

/**
 * SELECT puro sobre `reservation` (SELECT nativo). Los conteos reflejan el
 * estado vigente en el momento de la consulta (design §6): la captura del
 * rango histórico no retrocede.
 */
@Repository
public class NativeReportReservationRepository implements ReportReservationRepository {

	private static final String IN_RANGE = """
			FROM reservation
			WHERE reservation_date >= :from
			  AND reservation_date <= :to
			""";

	private final EntityManager entityManager;

	public NativeReportReservationRepository(EntityManager entityManager) {
		this.entityManager = entityManager;
	}

	@Override
	public List<ReservationPeriodRow> countsByPeriod(LocalDate from, LocalDate to, ReportPeriod period) {
		String periodExpression = period.expression().replace("business_date", "reservation_date");
		List<Tuple> tuples = entityManager.createNativeQuery("""
				SELECT %s AS period,
				       COUNT(*) AS created,
				       SUM(CASE WHEN status = 'NO_SHOW' THEN 1 ELSE 0 END) AS noShow,
				       SUM(CASE WHEN status = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelled,
				       SUM(CASE WHEN status IN ('SEATED', 'COMPLETED') THEN 1 ELSE 0 END) AS seated,
				       SUM(CASE WHEN status IN ('PENDING', 'CONFIRMED') THEN 1 ELSE 0 END) AS confirmed,
				       SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed
				""".formatted(periodExpression) + IN_RANGE + """
				GROUP BY %s
				ORDER BY %s
				""".formatted(periodExpression, periodExpression), Tuple.class)
				.setParameter("from", from)
				.setParameter("to", to)
				.getResultList();
		return tuples.stream()
				.map(tuple -> toPeriodRow(period, tuple))
				.toList();
	}

	@Override
	public ReservationTotalsRow totals(LocalDate from, LocalDate to) {
		Tuple tuple = (Tuple) entityManager.createNativeQuery("""
				SELECT COUNT(*) AS created,
				       SUM(CASE WHEN status = 'NO_SHOW' THEN 1 ELSE 0 END) AS noShow,
				       SUM(CASE WHEN status = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelled,
				       SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed
				""" + IN_RANGE, Tuple.class)
				.setParameter("from", from)
				.setParameter("to", to)
				.getSingleResult();
		return new ReservationTotalsRow(
				ProjectionNumbers.asCount(tuple.get("created")),
				ProjectionNumbers.asCount(tuple.get("noShow")),
				ProjectionNumbers.asCount(tuple.get("cancelled")),
				ProjectionNumbers.asCount(tuple.get("completed")));
	}

	private ReservationPeriodRow toPeriodRow(ReportPeriod period, Tuple tuple) {
		return new ReservationPeriodRow(
				(LocalDate) period.overlayKey(tuple.get("period")),
				ProjectionNumbers.asCount(tuple.get("created")),
				ProjectionNumbers.asCount(tuple.get("noShow")),
				ProjectionNumbers.asCount(tuple.get("cancelled")),
				ProjectionNumbers.asCount(tuple.get("seated")),
				ProjectionNumbers.asCount(tuple.get("confirmed")),
				ProjectionNumbers.asCount(tuple.get("completed")));
	}
}
