package com.luis_jsx.bistro_360.auth.domain;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import org.hibernate.annotations.BatchSize;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "users")
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 160)
	private String email;

	@Column(name = "password_hash", nullable = false, length = 100)
	private String passwordHash;

	@Column(name = "full_name", nullable = false, length = 120)
	private String fullName;

	@Column(nullable = false)
	private boolean enabled;

	@Column(name = "last_login_at")
	private LocalDateTime lastLoginAt;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Version
	@Column(nullable = false)
	private Integer version;

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(
			name = "user_roles",
			joinColumns = @JoinColumn(name = "user_id"),
			inverseJoinColumns = @JoinColumn(name = "role_id"))
	@BatchSize(size = 20)
	private Set<Role> roles = new LinkedHashSet<>();

	protected User() {
	}

	public static User create(String email, String passwordHash, String fullName, Set<Role> roles,
			LocalDateTime now) {
		User user = new User();
		user.email = email;
		user.passwordHash = passwordHash;
		user.fullName = fullName;
		user.enabled = true;
		user.createdAt = now;
		user.updatedAt = now;
		user.roles = new LinkedHashSet<>(roles);
		return user;
	}

	public void updateFullName(String fullName, LocalDateTime now) {
		this.fullName = fullName;
		this.updatedAt = now;
	}

	public void changeEnabled(boolean enabled, LocalDateTime now) {
		this.enabled = enabled;
		this.updatedAt = now;
	}

	public void changePassword(String passwordHash, LocalDateTime now) {
		this.passwordHash = passwordHash;
		this.updatedAt = now;
	}

	public void replaceRoles(Set<Role> roles, LocalDateTime now) {
		this.roles.clear();
		this.roles.addAll(roles);
		this.updatedAt = now;
	}

	public boolean hasRole(String code) {
		return roles.stream().anyMatch(role -> role.getCode().equals(code));
	}

	public Long getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public String getFullName() {
		return fullName;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public LocalDateTime getLastLoginAt() {
		return lastLoginAt;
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

	public Set<Role> getRoles() {
		return Collections.unmodifiableSet(roles);
	}
}
