package com.luis_jsx.bistro_360.menu.domain;

import java.math.BigDecimal;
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
import jakarta.persistence.Version;

@Entity
@Table(name = "dish")
public class Dish {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "category_id", nullable = false)
	private Category category;

	@Column(nullable = false, length = 120)
	private String name;

	@Column(columnDefinition = "TEXT")
	private String description;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal price;

	@Column(name = "image_url", length = 500)
	private String imageUrl;

	@Column(nullable = false)
	private boolean available;

	@Column(name = "deleted_at")
	private LocalDateTime deletedAt;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Version
	@Column(nullable = false)
	private Integer version;

	protected Dish() {
	}

	public static Dish create(Category category, String name, String description, BigDecimal price,
			String imageUrl, boolean available, LocalDateTime now) {
		Dish dish = new Dish();
		dish.category = category;
		dish.name = name;
		dish.description = description;
		dish.price = price;
		dish.imageUrl = imageUrl;
		dish.available = available;
		dish.version = 0;
		dish.createdAt = now;
		dish.updatedAt = now;
		return dish;
	}

	public void replaceDetails(Category category, String name, String description, BigDecimal price,
			String imageUrl) {
		this.category = category;
		this.name = name;
		this.description = description;
		this.price = price;
		this.imageUrl = imageUrl;
	}

	public void changeAvailability(boolean available) {
		this.available = available;
	}

	public void markDeleted(LocalDateTime now) {
		this.deletedAt = now;
		this.available = false;
	}

	public void touch(LocalDateTime now) {
		this.updatedAt = now;
	}

	public boolean isDeleted() {
		return deletedAt != null;
	}

	public Long getId() {
		return id;
	}

	public Category getCategory() {
		return category;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public boolean isAvailable() {
		return available;
	}

	public LocalDateTime getDeletedAt() {
		return deletedAt;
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
