package com.luis_jsx.bistro_360.report.domain;

import java.time.LocalDate;
import java.util.List;

/**
 * Repos de solo lectura del módulo `report` (design §1): agregados sobre
 * `orders`/`order_item` con SELECT puro. Jamás escriben y jamás reutilizan
 * los repos de `order`/`menu` — los agregados de reportes viven solo aquí.
 */
public interface ReportOrderRepository {

	List<RevenuePeriodRow> revenueByPeriod(LocalDate from, LocalDate to, ReportPeriod period);

	SalesTotalsRow revenueTotals(LocalDate from, LocalDate to);

	List<TopDishRow> topDishes(LocalDate from, LocalDate to, int limit);
}
