package com.luis_jsx.bistro_360.reservation;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.luis_jsx.bistro_360.reservation.application.SlotWindow;

class SlotWindowTest {

	@Test
	void alignUpSnapsToGrid() {
		LocalDateTime instant = LocalDateTime.of(2026, 11, 3, 19, 17);
		assertThat(SlotWindow.alignUp(instant, 30)).isEqualTo(LocalDateTime.of(2026, 11, 3, 19, 30));
	}

	@Test
	void alignUpReturnsExactGridPointUnchanged() {
		LocalDateTime instant = LocalDateTime.of(2026, 11, 3, 19, 30, 17);
		assertThat(SlotWindow.alignUp(instant, 30)).isEqualTo(LocalDateTime.of(2026, 11, 3, 19, 30));
	}

	@Test
	void candidateStartsExcludeStartThatDoesNotFit() {
		LocalDateTime open = LocalDateTime.of(2026, 11, 3, 18, 0);
		LocalDateTime close = LocalDateTime.of(2026, 11, 3, 21, 0);
		List<LocalDateTime> starts = SlotWindow.candidateStarts(open, close, 90, 30);
		assertThat(starts).containsExactly(
				LocalDateTime.of(2026, 11, 3, 18, 0),
				LocalDateTime.of(2026, 11, 3, 18, 30),
				LocalDateTime.of(2026, 11, 3, 19, 0),
				LocalDateTime.of(2026, 11, 3, 19, 30));
	}

	@Test
	void blocksSplitMealIntoContiguousGridBlocks() {
		LocalDateTime start = LocalDateTime.of(2026, 11, 3, 19, 0);
		List<SlotWindow.SlotKey> blocks = SlotWindow.blocks(start, 90, 30);
		assertThat(blocks).containsExactly(
				new SlotWindow.SlotKey(LocalDate.of(2026, 11, 3), LocalTime.of(19, 0)),
				new SlotWindow.SlotKey(LocalDate.of(2026, 11, 3), LocalTime.of(19, 30)),
				new SlotWindow.SlotKey(LocalDate.of(2026, 11, 3), LocalTime.of(20, 0)));
	}

	@Test
	void blocksCrossingMidnightUseNextDay() {
		LocalDateTime start = LocalDateTime.of(2026, 11, 3, 23, 30);
		List<SlotWindow.SlotKey> blocks = SlotWindow.blocks(start, 60, 30);
		assertThat(blocks).containsExactly(
				new SlotWindow.SlotKey(LocalDate.of(2026, 11, 3), LocalTime.of(23, 30)),
				new SlotWindow.SlotKey(LocalDate.of(2026, 11, 4), LocalTime.of(0, 0)));
	}

	@Test
	void overlapsIsInclusiveOpenEnded() {
		LocalDateTime s1 = LocalDateTime.of(2026, 11, 3, 19, 0);
		LocalDateTime e1 = LocalDateTime.of(2026, 11, 3, 20, 30);
		assertThat(SlotWindow.overlaps(s1, e1, LocalDateTime.of(2026, 11, 3, 20, 30),
				LocalDateTime.of(2026, 11, 3, 21, 0))).isFalse();
		assertThat(SlotWindow.overlaps(s1, e1, LocalDateTime.of(2026, 11, 3, 20, 0),
				LocalDateTime.of(2026, 11, 3, 21, 0))).isTrue();
	}
}
