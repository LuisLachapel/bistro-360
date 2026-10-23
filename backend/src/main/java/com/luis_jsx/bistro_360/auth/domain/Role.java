package com.luis_jsx.bistro_360.auth.domain;

import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "roles")
public class Role {

	@Id
	@Column(nullable = false)
	private Short id;

	@Column(nullable = false, length = 20)
	private String code;

	@Column(nullable = false, length = 40)
	private String name;

	protected Role() {
	}

	public Short getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public String getName() {
		return name;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof Role role)) {
			return false;
		}
		return id != null && id.equals(role.id);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(id);
	}
}
