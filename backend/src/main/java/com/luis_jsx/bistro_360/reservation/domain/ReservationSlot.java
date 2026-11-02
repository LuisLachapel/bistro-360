package com.luis_jsx.bistro_360.reservation.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "reservation_slot")
public class ReservationSlot {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "reservation_id", nullable = false)
	private Reservation reservation;

	@Column(name = "table_id", nullable = false)
	private Long tableId;

	@Column(name = "slot_date", nullable = false)
	private LocalDate slotDate;

	@Column(name = "slot_start", nullable = false)
	private LocalTime slotStart;

	@Column(name = "released_at")
	private LocalDateTime releasedAt;

	protected ReservationSlot() {
	}

	public static ReservationSlot allocate(Reservation reservation, Long tableId, LocalDate slotDate,
			LocalTime slotStart) {
		ReservationSlot slot = new ReservationSlot();
		slot.reservation = reservation;
		slot.tableId = tableId;
		slot.slotDate = slotDate;
		slot.slotStart = slotStart;
		return slot;
	}

	public void release(LocalDateTime releasedAt) {
		this.releasedAt = releasedAt;
	}

	public boolean isActive() {
		return releasedAt == null;
	}

	public Long getId() {
		return id;
	}

	public Reservation getReservation() {
		return reservation;
	}

	public Long getTableId() {
		return tableId;
	}

	public LocalDate getSlotDate() {
		return slotDate;
	}

	public LocalTime getSlotStart() {
		return slotStart;
	}

	public LocalDateTime getReleasedAt() {
		return releasedAt;
	}
}
