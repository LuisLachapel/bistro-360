package com.luis_jsx.bistro_360.report.domain;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;

/**
 * SELECT puro con SQL nativo sobre `orders`/`order_item`. Las ventas leen las
 * columnas congeladas al cierre (§9.3): jamás recalculan desde `order_item`.
 */
@Repository
public class NativeReportOrderRepository implements ReportOrderRepository {

	private static final String CLOSED_AND_IN_RANGE = """
			FROM orders
			WHERE status = 'CLOSED'
			  AND business_date >= :from
			  AND business_date <= :to
			""";

	private final EntityManager entityManager;

	public NativeReportOrderRepository(EntityManager entityManager) {
		this.entityManager = entityManager;
	}

	@Override
	public List<RevenuePeriodRow> revenueByPeriod(LocalDate from, LocalDate to, ReportPeriod period) {
		List<Tuple> tuples = entityManager.createNativeQuery("""
				SELECT %s AS period,
				       SUM(subtotal + tax) AS sales,
				       SUM(tip) AS tips,
				       SUM(total) AS total,
				       COUNT(*) AS orders
				""".formatted(period.expression()) + CLOSED_AND_IN_RANGE + """
				GROUP BY %s
				ORDER BY %s
				""".formatted(period.expression(), period.expression()), Tuple.class)
				.setParameter("from", from)
				.setParameter("to", to)
				.getResultList();
		return tuples.stream()
				.map(tuple -> toRevenuePeriodRow(period, tuple))
				.toList();
	}

	@Override
	public SalesTotalsRow revenueTotals(LocalDate from, LocalDate to) {
		Tuple tuple = (Tuple) entityManager.createNativeQuery("""
				SELECT COALESCE(SUM(subtotal + tax), 0) AS sales,
				       COALESCE(SUM(tip), 0) AS tips,
				       COALESCE(SUM(total), 0) AS total,
				       COUNT(*) AS orders
				""" + CLOSED_AND_IN_RANGE, Tuple.class)
				.setParameter("from", from)
				.setParameter("to", to)
				.getSingleResult();
		return new SalesTotalsRow(
				ProjectionNumbers.asBigDecimal(tuple.get("sales")),
				ProjectionNumbers.asBigDecimal(tuple.get("tips")),
				ProjectionNumbers.asBigDecimal(tuple.get("total")),
				ProjectionNumbers.asCount(tuple.get("orders")));
	}

	@Override
	public List<TopDishRow> topDishes(LocalDate from, LocalDate to, int limit) {
		// Sin join a `dish`: el snapshot (dish_id, dish_name) vive en order_item,
		// así que un plato borrado lógicamente sigue apareciendo (design §3).
		List<Tuple> tuples = entityManager.createNativeQuery("""
				SELECT oi.dish_id AS dishId,
				       oi.dish_name AS dishName,
				       SUM(oi.quantity) AS sold
				FROM order_item oi
				JOIN orders o ON o.id = oi.order_id
				WHERE o.status = 'CLOSED'
				  AND o.business_date >= :from
				  AND o.business_date <= :to
				GROUP BY oi.dish_id, oi.dish_name
				ORDER BY sold DESC, dishId ASC
				""", Tuple.class)
				.setParameter("from", from)
				.setParameter("to", to)
				// LIMIT parametrizado para no intercalar texto en el SQL.
				.setMaxResults(limit)
				.getResultList();
		return tuples.stream()
				.map(tuple -> new TopDishRow(
						ProjectionNumbers.asCount(tuple.get("dishId")),
						String.valueOf(tuple.get("dishName")),
						ProjectionNumbers.asCount(tuple.get("sold"))))
				.toList();
	}

	private RevenuePeriodRow toRevenuePeriodRow(ReportPeriod period, Tuple tuple) {
		Object rawPeriod = tuple.get("period");
		return new RevenuePeriodRow(
				(LocalDate) period.overlayKey(rawPeriod),
				ProjectionNumbers.asBigDecimal(tuple.get("sales")),
				ProjectionNumbers.asBigDecimal(tuple.get("tips")),
				ProjectionNumbers.asBigDecimal(tuple.get("total")),
				ProjectionNumbers.asCount(tuple.get("orders")));
	}
}
