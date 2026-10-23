package com.luis_jsx.bistro_360.config.settings.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "restaurant_config")
public class RestaurantConfig {

	@Id
	@Column(name = "id", nullable = false)
	private Byte id;

	@Column(name = "timezone", nullable = false, length = 50)
	private String timezone;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(name = "currency", nullable = false, columnDefinition = "CHAR(3)")
	private String currency;

	@Column(name = "slot_minutes", nullable = false)
	private Short slotMinutes;

	@Column(name = "meal_duration_minutes", nullable = false)
	private Short mealDurationMinutes;

	@Column(name = "reservation_hold_minutes", nullable = false)
	private Short reservationHoldMinutes;

	@Column(name = "cancellation_window_hours", nullable = false)
	private Short cancellationWindowHours;

	@Column(name = "tax_rate", nullable = false, precision = 5, scale = 4)
	private BigDecimal taxRate;

	@Column(name = "tip_rate", nullable = false, precision = 5, scale = 4)
	private BigDecimal tipRate;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Version
	@Column(name = "version", nullable = false)
	private Integer version;

	protected RestaurantConfig() {
	}

	public void update(String timezone, String currency, short slotMinutes, short mealDurationMinutes,
			short reservationHoldMinutes, short cancellationWindowHours, BigDecimal taxRate, BigDecimal tipRate,
			LocalDateTime updatedAt) {
		this.timezone = timezone;
		this.currency = currency;
		this.slotMinutes = slotMinutes;
		this.mealDurationMinutes = mealDurationMinutes;
		this.reservationHoldMinutes = reservationHoldMinutes;
		this.cancellationWindowHours = cancellationWindowHours;
		this.taxRate = taxRate;
		this.tipRate = tipRate;
		this.updatedAt = updatedAt;
	}

	public Byte getId() {
		return id;
	}

	public String getTimezone() {
		return timezone;
	}

	public String getCurrency() {
		return currency;
	}

	public Short getSlotMinutes() {
		return slotMinutes;
	}

	public Short getMealDurationMinutes() {
		return mealDurationMinutes;
	}

	public Short getReservationHoldMinutes() {
		return reservationHoldMinutes;
	}

	public Short getCancellationWindowHours() {
		return cancellationWindowHours;
	}

	public BigDecimal getTaxRate() {
		return taxRate;
	}

	public BigDecimal getTipRate() {
		return tipRate;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public Integer getVersion() {
		return version;
	}
}
