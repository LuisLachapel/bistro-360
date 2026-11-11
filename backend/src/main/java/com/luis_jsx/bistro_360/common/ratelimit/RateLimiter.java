package com.luis_jsx.bistro_360.common.ratelimit;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Núcleo de ventana fija del limitador (Fase 7, design §1). Estado en memoria
 * por instancia: cada clave `(endpoint, ip[, email])` lleva su ventana y
 * contador. Al vencer la ventana la clave se reinicia; `sweep()` es best-effort
 * para no acumular claves inactivas indefinidamente.
 */
public final class RateLimiter {

	private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

	/**
	 * Cuenta una petición sobre la clave.
	 *
	 * @return `0` si la petición cabe en el límite (quedó contada), o los
	 *         segundos de espera (≥ 1) para el `Retry-After` cuando excede.
	 */
	public long checkAndCount(String key, int limit, Duration window) {
		long nowSec = System.currentTimeMillis() / 1000;
		long windowSec = Math.max(1, window.toSeconds());
		Window current = windows.compute(key, (unusedKey, existing) -> {
			if (existing == null || nowSec >= existing.start + windowSec) {
				// Ventana nueva: esta petición la abre con cuenta 1.
				return new Window(nowSec - nowSec % windowSec);
			}
			existing.count.incrementAndGet();
			return existing;
		});
		if (current.count.get() <= limit) {
			if (windows.size() > 1024) {
				sweep(nowSec, windowSec);
			}
			return 0;
		}
		return Math.max(1, (current.start + windowSec) - nowSec);
	}

	/** Limpieza perezosa: descarta ventanas vencidas (best-effort). */
	private void sweep(long nowSec, long windowSec) {
		windows.values().removeIf(existing -> nowSec >= existing.start + windowSec);
	}

	/** Visible para tests: cuenta vigente de la clave (0 si no hay ventana). */
	public int peekCount(String key) {
		Window window = windows.get(key);
		return window == null ? 0 : window.count.get();
	}

	/** Visible para tests: descarta todo el estado (aislar escenarios). */
	public void reset() {
		windows.clear();
	}

	private static final class Window {
		private final long start;
		private final AtomicInteger count = new AtomicInteger(1);

		private Window(long start) {
			this.start = start;
		}
	}
}
