package com.luis_jsx.bistro_360.reservation.application;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Rejilla de slots pura (sin JPA ni Spring). La rejilla se ancla a la medianoche
 * del reloj de pared ({{@code MINUTE(slot_start) IN (0, 30)}}), por lo que cada
 * inicio se alinea hacia arriba a un múltiplo de {@code slotMinutes}. Un bloque
 * que cae después de la medianoche pertenece al día de rejilla siguiente.
 */
public final class SlotWindow {

	private SlotWindow() {
	}

	/** Inicio alineado hacia arriba a la rejilla (anclada a la medianoche). */
	public static LocalDateTime alignUp(LocalDateTime instant, int slotMinutes) {
		LocalDateTime minute = instant.withSecond(0);
		int remainder = minute.toLocalTime().toSecondOfDay() % (slotMinutes * 60);
		if (remainder == 0) {
			return minute;
		}
		return minute.plusSeconds(slotMinutes * 60 - remainder);
	}

	/**
	 * Inicios candidatos de la comida dentro de la ventana operativa
	 * {@code [open, close)}: cada {@code open} del tramo alineado hacia arriba
	 * hasta el último inicio que deja terminar la comida antes del cierre.
	 */
	public static List<LocalDateTime> candidateStarts(LocalDateTime open, LocalDateTime close,
			int mealDurationMinutes, int slotMinutes) {
		List<LocalDateTime> starts = new ArrayList<>();
		LocalDateTime first = alignUp(open, slotMinutes);
		LocalDateTime lastStart = close.minusMinutes(mealDurationMinutes);
		for (LocalDateTime start = first; !start.isAfter(lastStart); start = start.plusMinutes(slotMinutes)) {
			starts.add(start);
		}
		return starts;
	}

	/**
	 * Bloques de rejilla (slot_date, slot_start) de una comida completa: un
	 * {@code reservation_slot} por bloque contiguo de {@code slotMinutes}. Un
	 * bloque que cae después de la medianoche lleva el {@code slot_date} del día
	 * siguiente.
	 */
	public static List<SlotKey> blocks(LocalDateTime start, int mealDurationMinutes, int slotMinutes) {
		List<SlotKey> blocks = new ArrayList<>();
		int offset = 0;
		while (offset < mealDurationMinutes) {
			LocalDateTime blockStart = start.plusSeconds(offset * 60L);
			LocalTime slotStart = LocalTime.ofSecondOfDay(blockStart.toLocalTime().toSecondOfDay() % 86400);
			blocks.add(new SlotKey(blockStart.toLocalDate(), slotStart));
			offset += slotMinutes;
		}
		return blocks;
	}

	/** Dos ventanas `[start, end)` se solapan. */
	public static boolean overlaps(LocalDateTime aStart, LocalDateTime aEnd, LocalDateTime bStart,
			LocalDateTime bEnd) {
		return aStart.isBefore(bEnd) && bStart.isBefore(aEnd);
	}

	/**
	 * Momento en que la comida {@code sits from now} termina, usando una
	 * duración en minutos sobre el reloj de pared.
	 */
	public static LocalDateTime endOf(LocalDateTime start, int minutes) {
		return start.plusMinutes(minutes);
	}

	public record SlotKey(LocalDate slotDate, LocalTime slotStart) {
	}
}
