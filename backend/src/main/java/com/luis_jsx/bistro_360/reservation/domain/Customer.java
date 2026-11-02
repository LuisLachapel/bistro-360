package com.luis_jsx.bistro_360.reservation.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "customer")
public class Customer {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "full_name", nullable = false, length = 120)
	private String fullName;

	@Column(length = 160)
	private String email;

	@Column(length = 30)
	private String phone;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Version
	@Column(nullable = false)
	private Integer version;

	protected Customer() {
	}

	public static Customer create(String fullName, String email, String phone, LocalDateTime now) {
		Customer customer = new Customer();
		customer.fullName = fullName;
		customer.email = email;
		customer.phone = phone;
		customer.version = 0;
		customer.createdAt = now;
		customer.updatedAt = now;
		return customer;
	}

	public void replaceDetails(String fullName, String email, String phone, LocalDateTime now) {
		this.fullName = fullName;
		this.email = email;
		this.phone = phone;
		this.updatedAt = now;
	}

	public void touch(LocalDateTime now) {
		this.updatedAt = now;
	}

	public Long getId() {
		return id;
	}

	public String getFullName() {
		return fullName;
	}

	public String getEmail() {
		return email;
	}

	public String getPhone() {
		return phone;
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
