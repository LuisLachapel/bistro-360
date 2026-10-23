package com.luis_jsx.bistro_360.menu.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "category")
public class Category {

	private static final short DEFAULT_DISPLAY_ORDER = 0;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 80)
	private String name;

	@Column(nullable = false, length = 80)
	private String slug;

	@Column(length = 255)
	private String description;

	@Column(name = "display_order", nullable = false)
	private short displayOrder;

	@Column(nullable = false)
	private boolean active;

	@Version
	@Column(nullable = false)
	private Integer version;

	protected Category() {
	}

	public static Category create(String name, String slug, String description, Short displayOrder) {
		Category category = new Category();
		category.name = name;
		category.slug = slug;
		category.description = description;
		category.displayOrder = displayOrder == null ? DEFAULT_DISPLAY_ORDER : displayOrder;
		category.active = true;
		category.version = 0;
		return category;
	}

	public void rename(String name) {
		this.name = name;
	}

	public void changeSlug(String slug) {
		this.slug = slug;
	}

	public void changeDescription(String description) {
		this.description = description;
	}

	public void changeDisplayOrder(short displayOrder) {
		this.displayOrder = displayOrder;
	}

	public void deactivate() {
		this.active = false;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getSlug() {
		return slug;
	}

	public String getDescription() {
		return description;
	}

	public short getDisplayOrder() {
		return displayOrder;
	}

	public boolean isActive() {
		return active;
	}

	public Integer getVersion() {
		return version;
	}
}
