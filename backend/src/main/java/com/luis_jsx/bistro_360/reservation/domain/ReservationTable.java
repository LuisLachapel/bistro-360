package com.luis_jsx.bistro_360.reservation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "reservation_table")
@IdClass(ReservationTableId.class)
public class ReservationTable {

	@Id
	@Column(name = "reservation_id", nullable = false)
	private Long reservationId;

	@Id
	@Column(name = "table_id", nullable = false)
	private Long tableId;

	protected ReservationTable() {
	}

	public ReservationTable(Long reservationId, Long tableId) {
		this.reservationId = reservationId;
		this.tableId = tableId;
	}

	public Long getReservationId() {
		return reservationId;
	}

	public Long getTableId() {
		return tableId;
	}
}
