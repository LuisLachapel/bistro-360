package com.luis_jsx.bistro_360.dining.domain;

import java.time.LocalDateTime;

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
@Table(name = "table_occupancy")
public class TableOccupancy {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "table_id", nullable = false)
	private RestaurantTable table;

	@Column(name = "reservation_id")
	private Long reservationId;

	@Column(name = "order_id")
	private Long orderId;

	@Column(name = "seated_at", nullable = false)
	private LocalDateTime seatedAt;

	@Column(name = "expected_release_at")
	private LocalDateTime expectedReleaseAt;

	@Column(name = "released_at")
	private LocalDateTime releasedAt;

	protected TableOccupancy() {
	}

	public static TableOccupancy seat(RestaurantTable table, Long reservationId, Long orderId,
			LocalDateTime seatedAt, LocalDateTime expectedReleaseAt) {
		TableOccupancy occupancy = new TableOccupancy();
		occupancy.table = table;
		occupancy.reservationId = reservationId;
		occupancy.orderId = orderId;
		occupancy.seatedAt = seatedAt;
		occupancy.expectedReleaseAt = expectedReleaseAt;
		return occupancy;
	}

	public void release(LocalDateTime releasedAt) {
		this.releasedAt = releasedAt;
	}

	public void linkOrder(Long orderId) {
		this.orderId = orderId;
	}

	public boolean isActive() {
		return releasedAt == null;
	}

	public Long getId() {
		return id;
	}

	public RestaurantTable getTable() {
		return table;
	}

	public Long getTableId() {
		return table.getId();
	}

	public Long getReservationId() {
		return reservationId;
	}

	public Long getOrderId() {
		return orderId;
	}

	public LocalDateTime getSeatedAt() {
		return seatedAt;
	}

	public LocalDateTime getExpectedReleaseAt() {
		return expectedReleaseAt;
	}

	public LocalDateTime getReleasedAt() {
		return releasedAt;
	}
}
