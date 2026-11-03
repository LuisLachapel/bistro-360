package com.luis_jsx.bistro_360.order.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import com.luis_jsx.bistro_360.auth.domain.User;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;

@Entity
@Table(name = "orders")
public class Order {

	public enum Channel {
		DINE_IN, TAKEOUT, DELIVERY
	}

	public enum Status {
		OPEN, CLOSED, CANCELLED;

		public boolean isOpen() {
			return this == OPEN;
		}
	}

	private static final int MONEY_SCALE = 2;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "reservation_id")
	private Long reservationId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "table_id")
	private RestaurantTable table;

	@Column(name = "customer_id")
	private Long customerId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Channel channel;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Status status;

	@Column(name = "opened_at", nullable = false)
	private LocalDateTime openedAt;

	@Column(name = "closed_at")
	private LocalDateTime closedAt;

	@Column(name = "business_date")
	private LocalDate businessDate;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal subtotal;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal tax;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal tip;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal total;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "created_by", nullable = false)
	private User createdBy;

	@Column(name = "cancelled_at")
	private LocalDateTime cancelledAt;

	@Column(name = "cancel_reason", length = 255)
	private String cancelReason;

	@Version
	@Column(nullable = false)
	private Integer version;

	protected Order() {
	}

	public static Order open(User createdBy, Long reservationId, RestaurantTable table, Long customerId,
			Channel channel, LocalDateTime openedAt) {
		Order order = new Order();
		order.createdBy = createdBy;
		order.reservationId = reservationId;
		order.table = table;
		order.customerId = customerId;
		order.channel = channel;
		order.status = Status.OPEN;
		order.openedAt = openedAt;
		order.subtotal = BigDecimal.ZERO.setScale(MONEY_SCALE);
		order.tax = BigDecimal.ZERO.setScale(MONEY_SCALE);
		order.tip = BigDecimal.ZERO.setScale(MONEY_SCALE);
		order.total = BigDecimal.ZERO.setScale(MONEY_SCALE);
		order.version = 0;
		return order;
	}

	/**
	 * Recalcula los totales con las tasas vigentes; la devolución de `subtotal`
	 * toma las líneas. Ninguna operación del cliente define estos importes.
	 */
	public void recalculateTotals(BigDecimal subtotal, BigDecimal taxRate, BigDecimal tipRate) {
		this.subtotal = subtotal.setScale(MONEY_SCALE);
		this.tax = round(subtotal.multiply(taxRate));
		this.tip = channel == Channel.DINE_IN ? round(subtotal.multiply(tipRate))
				: BigDecimal.ZERO.setScale(MONEY_SCALE);
		this.total = subtotal.add(this.tax).add(this.tip);
	}

	public void close(LocalDateTime closedAt, LocalDate businessDate) {
		this.status = Status.CLOSED;
		this.closedAt = closedAt;
		this.businessDate = businessDate;
	}

	public void cancel(LocalDateTime cancelledAt, String cancelReason) {
		this.status = Status.CANCELLED;
		this.cancelledAt = cancelledAt;
		this.cancelReason = cancelReason;
		this.tip = BigDecimal.ZERO.setScale(MONEY_SCALE);
		this.total = subtotal.add(tax);
	}

	private static BigDecimal round(BigDecimal value) {
		return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
	}

	public Long getId() {
		return id;
	}

	public Long getReservationId() {
		return reservationId;
	}

	public RestaurantTable getTable() {
		return table;
	}

	public Long getTableId() {
		return table == null ? null : table.getId();
	}

	public Long getCustomerId() {
		return customerId;
	}

	public Channel getChannel() {
		return channel;
	}

	public Status getStatus() {
		return status;
	}

	public boolean isOpen() {
		return status.isOpen();
	}

	public LocalDateTime getOpenedAt() {
		return openedAt;
	}

	public LocalDateTime getClosedAt() {
		return closedAt;
	}

	public LocalDate getBusinessDate() {
		return businessDate;
	}

	public BigDecimal getSubtotal() {
		return subtotal;
	}

	public BigDecimal getTax() {
		return tax;
	}

	public BigDecimal getTip() {
		return tip;
	}

	public BigDecimal getTotal() {
		return total;
	}

	public User getCreatedBy() {
		return createdBy;
	}

	public Long getCreatedById() {
		return createdBy.getId();
	}

	public LocalDateTime getCancelledAt() {
		return cancelledAt;
	}

	public String getCancelReason() {
		return cancelReason;
	}

	public Integer getVersion() {
		return version;
	}
}
