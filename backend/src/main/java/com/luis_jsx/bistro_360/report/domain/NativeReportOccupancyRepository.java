package com.luis_jsx.bistro_360.report.domain;

import java.time.LocalDateTime;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;

/**
 * SELECT puro sobre `table_occupancy`. El ancla es `seated_at`: el servicio
 * convierte el rango operativo (por días) a timestamps UTC con la zona de
 * `restaurant_config` antes de llamar. La duración media solo considera
 * ocupaciones con `released_at` NOT NULL (design §5).
 */
@Repository
public class NativeReportOccupancyRepository implements ReportOccupancyRepository {

	private final EntityManager entityManager;

	public NativeReportOccupancyRepository(EntityManager entityManager) {
		this.entityManager = entityManager;
	}

	@Override
	public OccupancyStatsRow stats(LocalDateTime fromInclusive, LocalDateTime toExclusive) {
		Tuple tuple = (Tuple) entityManager.createNativeQuery("""
				SELECT COUNT(*) AS occupancyCount,
				       COUNT(DISTINCT table_id) AS uniqueTables,
				       COALESCE(SUM(CASE WHEN reservation_id IS NOT NULL THEN 1 ELSE 0 END), 0) AS withReservation,
				       COALESCE(SUM(CASE WHEN reservation_id IS NULL THEN 1 ELSE 0 END), 0) AS walkIn,
				       AVG(CASE WHEN released_at IS NOT NULL
				                THEN TIMESTAMPDIFF(SECOND, seated_at, released_at) END) AS averageSeconds
				FROM table_occupancy
				WHERE seated_at >= :from
				  AND seated_at < :to
				""", Tuple.class)
				.setParameter("from", fromInclusive)
				.setParameter("to", toExclusive)
				.getSingleResult();
		return new OccupancyStatsRow(
				ProjectionNumbers.asCount(tuple.get("occupancyCount")),
				ProjectionNumbers.asCount(tuple.get("uniqueTables")),
				ProjectionNumbers.asCount(tuple.get("withReservation")),
				ProjectionNumbers.asCount(tuple.get("walkIn")),
				ProjectionNumbers.averageToBigDecimal(tuple.get("averageSeconds")));
	}
}
