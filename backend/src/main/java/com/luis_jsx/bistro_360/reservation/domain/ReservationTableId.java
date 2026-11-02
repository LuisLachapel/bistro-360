package com.luis_jsx.bistro_360.reservation.domain;

import java.io.Serializable;

import jakarta.persistence.Column;

public class ReservationTableId implements Serializable {

	@Column(name = "reservation_id", nullable = false)
	private Long reservationId;

	@Column(name = "table_id", nullable = false)
	private Long tableId;

	public ReservationTableId() {
	}

	public ReservationTableId(Long reservationId, Long tableId) {
		this.reservationId = reservationId;
		this.tableId = tableId;
	}

	@Override
	public boolean equals(Object obj) {
		if (obj == this) {
			return true;
		}
		if (obj == null || getClass() != obj.getClass()) {
			return false;
		}
		ReservationTableId other = (ReservationTableId) obj;
		return java.util.Objects.equals(reservationId, other.reservationId)
				&& java.util.Objects.equals(tableId, other.tableId);
	}

	@Override
	public int hashCode() {
		return java.util.Objects.hash(reservationId, tableId);
	}
}
