package com.luis_jsx.bistro_360.report.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;

/**
 * Agrupación de períodos de los reportes de solo lectura (design §4).
 *
 * <ul>
 *   <li>`DAY`: un elemento por día (etiqueta ISO `2026-10-01`).</li>
 *   <li>`WEEK`: semanas ISO que arrancan lunes (riesgo asumido del plan;
 *       etiqueta ISO del lunes `2026-10-05`).</li>
 *   <li>`MONTH`: meses calendario (etiqueta `2026-10`).</li>
 * </ul>
 *
 * La expresión SQL de cada grupo se evalúa sobre `business_date` (pedidos) o
 * `reservation_date` (reservas); la serie continua la rellena el servicio en
 * Java superponiendo las filas del motor sobre el esqueleto calendario.
 */
public enum ReportPeriod {

	DAY {
		@Override
		public String expression() {
			return "business_date";
		}

		@Override
		public LocalDate firstPeriodStart(LocalDate from) {
			return from;
		}

		@Override
		public LocalDate lastPeriodStart(LocalDate to) {
			return to;
		}

		@Override
		public LocalDate next(LocalDate periodStart) {
			return periodStart.plusDays(1);
		}

		@Override
		public Object overlayKey(Object rawValue) {
			return rawValue instanceof java.sql.Date date ? date.toLocalDate() : rawValue;
		}

		@Override
		public String labelOf(LocalDate periodStart) {
			return periodStart.toString();
		}
	},

	WEEK {
		@Override
		public String expression() {
			// Semana ISO: lunes como día 1 (WEEKDAY es 0=lunes..6=domingo).
			return "DATE_SUB(business_date, INTERVAL WEEKDAY(business_date) DAY)";
		}

		@Override
		public LocalDate firstPeriodStart(LocalDate from) {
			return from.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
		}

		@Override
		public LocalDate lastPeriodStart(LocalDate to) {
			return to;
		}

		@Override
		public LocalDate next(LocalDate periodStart) {
			return periodStart.plusDays(7);
		}

		@Override
		public Object overlayKey(Object rawValue) {
			return rawValue instanceof java.sql.Date date ? date.toLocalDate() : rawValue;
		}

		@Override
		public String labelOf(LocalDate periodStart) {
			return periodStart.toString();
		}
	},

	MONTH {
		@Override
		public String expression() {
			return "DATE_FORMAT(business_date, '%Y-%m')";
		}

		@Override
		public LocalDate firstPeriodStart(LocalDate from) {
			return YearMonth.from(from).atDay(1);
		}

		@Override
		public LocalDate lastPeriodStart(LocalDate to) {
			return YearMonth.from(to).atDay(1);
		}

		@Override
		public LocalDate next(LocalDate periodStart) {
			return YearMonth.from(periodStart).plusMonths(1).atDay(1);
		}

		@Override
		public Object overlayKey(Object rawValue) {
			return YearMonth.parse(String.valueOf(rawValue)).atDay(1);
		}

		@Override
		public String labelOf(LocalDate periodStart) {
			return YearMonth.from(periodStart).toString();
		}
	};

	/** Expresión SQL nativa del grupo sobre la columna de fecha filtrada. */
	public abstract String expression();

	/** Primer período del esqueleto (para WEEK puede anteceder a `from`). */
	public abstract LocalDate firstPeriodStart(LocalDate from);

	/** Último período del esqueleto. */
	public abstract LocalDate lastPeriodStart(LocalDate to);

	public abstract LocalDate next(LocalDate periodStart);

	/** Normaliza el valor crudo de la DB a la clave de superposición (LocalDate). */
	public abstract Object overlayKey(Object rawValue);

	/** Etiqueta del período en la respuesta (`2026-10-05` o `2026-10`). */
	public abstract String labelOf(LocalDate periodStart);
}
