package com.luis_jsx.bistro_360.report.domain;

import java.time.LocalDateTime;

/**
 * Repos de solo lectura sobre `table_occupancy`. El ancla temporal es
 * `seated_at`; el servicio convierte el rango de fechas operativas a
 * timestamps UTC con la zona de `restaurant_config` (design §5).
 */
public interface ReportOccupancyRepository {

	OccupancyStatsRow stats(LocalDateTime fromInclusive, LocalDateTime toExclusive);
}
