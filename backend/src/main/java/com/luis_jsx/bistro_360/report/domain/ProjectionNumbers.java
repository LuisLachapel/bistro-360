package com.luis_jsx.bistro_360.report.domain;

import java.math.BigDecimal;

/** Normalización tolerante de tipos JDBC para proyecciones nativas (DECIMAL/COUNT/AVG). */
final class ProjectionNumbers {

	private ProjectionNumbers() {
	}

	static BigDecimal asBigDecimal(Object value) {
		if (value == null) {
			return java.math.BigDecimal.ZERO;
		}
		return value instanceof BigDecimal decimal ? decimal : new BigDecimal(String.valueOf(value));
	}

	static BigDecimal nullableBigDecimal(Object value) {
		return value == null ? null : asBigDecimal(value);
	}

	static long asCount(Object value) {
		if (value == null) {
			return 0L;
		}
		if (value instanceof Number number) {
			return number.longValue();
		}
		return Long.parseLong(String.valueOf(value));
	}

	/**
	 * MySQL cambia `AVG(Timestampdiff)` a `Double` por el driver: se convierte a
	 * `BigDecimal` exacto antes de redondear los minutos en el servicio.
	 */
	static BigDecimal averageToBigDecimal(Object value) {
		if (value == null) {
			return null;
		}
		if (value instanceof BigDecimal decimal) {
			return decimal;
		}
		return new BigDecimal(String.valueOf(value));
	}
}
