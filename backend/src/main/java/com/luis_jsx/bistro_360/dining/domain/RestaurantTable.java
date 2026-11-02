package com.luis_jsx.bistro_360.dining.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "restaurant_table")
public class RestaurantTable {

	public enum Status {
		AVAILABLE, OUT_OF_SERVICE
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 20)
	private String code;

	@Column(name = "capacity", nullable = false, columnDefinition = "TINYINT UNSIGNED")
	private Integer capacity;

	@Column(length = 40)
	private String zone;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private Status status;

	@Column(nullable = false)
	private boolean active;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Version
	@Column(nullable = false)
	private Integer version;

	protected RestaurantTable() {
	}

	public static RestaurantTable create(String code, Integer capacity, String zone, LocalDateTime now) {
		RestaurantTable table = new RestaurantTable();
		table.code = code;
		table.capacity = capacity;
		table.zone = zone;
		table.status = Status.AVAILABLE;
		table.active = true;
		table.version = 0;
		table.createdAt = now;
		table.updatedAt = now;
		return table;
	}

	public void replaceDetails(String code, Integer capacity, String zone, LocalDateTime now) {
		this.code = code;
		this.capacity = capacity;
		this.zone = zone;
		this.updatedAt = now;
	}

	public void changeStatus(Status newStatus, LocalDateTime now) {
		if (this.status == newStatus) {
			return;
		}
		this.status = newStatus;
		this.updatedAt = now;
	}

	public void deactivate(LocalDateTime now) {
		this.active = false;
		this.updatedAt = now;
	}

	public void touch(LocalDateTime now) {
		this.updatedAt = now;
	}

	public boolean isActive() {
		return active;
	}

	public boolean isAvailable() {
		return active && status == Status.AVAILABLE;
	}

	public Long getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public Integer getCapacity() {
		return capacity;
	}

	public String getZone() {
		return zone;
	}

	public Status getStatus() {
		return status;
	}

	public boolean getActive() {
		return active;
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
