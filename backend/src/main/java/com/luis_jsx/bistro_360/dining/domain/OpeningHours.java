package com.luis_jsx.bistro_360.dining.domain;

import java.time.LocalDateTime;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "opening_hours")
public class OpeningHours {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "day_of_week", nullable = false, columnDefinition = "TINYINT UNSIGNED")
	private Integer dayOfWeek;

	@Column(name = "opens_at", nullable = false)
	private LocalTime opensAt;

	@Column(name = "closes_at", nullable = false)
	private LocalTime closesAt;

	@Column(name = "crosses_midnight", nullable = false)
	private boolean crossesMidnight;

	@Column(nullable = false)
	private boolean active;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Version
	@Column(nullable = false)
	private Integer version;

	protected OpeningHours() {
	}

	/**
	 * Crea un tramo detectando el cruce de medianoche: si {@code closesAt <= opensAt}
	 * el cierre cae en el día siguiente.
	 */
	public static OpeningHours create(Integer dayOfWeek, LocalTime opensAt, LocalTime closesAt, LocalDateTime now) {
		OpeningHours hours = new OpeningHours();
		hours.dayOfWeek = dayOfWeek;
		hours.opensAt = opensAt;
		hours.closesAt = closesAt;
		hours.crossesMidnight = closesAt.compareTo(opensAt) <= 0;
		hours.active = true;
		hours.version = 0;
		hours.createdAt = now;
		hours.updatedAt = now;
		return hours;
	}

	public void replaceDetails(Integer dayOfWeek, LocalTime opensAt, LocalTime closesAt, LocalDateTime now) {
		this.dayOfWeek = dayOfWeek;
		this.opensAt = opensAt;
		this.closesAt = closesAt;
		this.crossesMidnight = closesAt.compareTo(opensAt) <= 0;
		this.updatedAt = now;
	}

	public void deactivate(LocalDateTime now) {
		this.active = false;
		this.updatedAt = now;
	}

	public void activate(LocalDateTime now) {
		this.active = true;
		this.updatedAt = now;
	}

	public void touch(LocalDateTime now) {
		this.updatedAt = now;
	}

	public boolean contains(LocalTime time) {
		if (!crossesMidnight) {
			return !time.isBefore(opensAt) && time.isBefore(closesAt);
		}
		return !time.isBefore(opensAt) || time.isBefore(closesAt);
	}

	public Integer getDayOfWeek() {
		return dayOfWeek;
	}

	public LocalTime getOpensAt() {
		return opensAt;
	}

	public LocalTime getClosesAt() {
		return closesAt;
	}

	public boolean isCrossesMidnight() {
		return crossesMidnight;
	}

	public boolean isActive() {
		return active;
	}

	public Long getId() {
		return id;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public Integer getVersion() {
		return version;
	}
}
