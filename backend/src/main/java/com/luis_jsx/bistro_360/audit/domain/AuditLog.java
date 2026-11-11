package com.luis_jsx.bistro_360.audit.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Bitácora append-only (Fase 7, design §3). Sin FK: la bitácora sobrevive al
 * borrado físico de los recursos referenciados. Solo escritura vía
 * `AuditRecorder`; lectura paginada vía `GET /api/v1/admin/audit`.
 */
@Entity
@Table(name = "audit_log")
public class AuditLog {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "event_at", nullable = false)
	private LocalDateTime eventAt;

	@Column(name = "actor_id")
	private Long actorId;

	@Column(name = "actor_email", nullable = false, length = 160)
	private String actorEmail;

	@Column(nullable = false, length = 40)
	private String action;

	@Column(name = "resource_type", nullable = false, length = 40)
	private String resourceType;

	@Column(name = "resource_id", length = 64)
	private String resourceId;

	@Column(name = "resource_version")
	private Integer resourceVersion;

	@Column(length = 1000)
	private String detail;

	protected AuditLog() {
	}

	public static AuditLog of(LocalDateTime eventAt, Long actorId, String actorEmail, String action,
			String resourceType, String resourceId, Integer resourceVersion, String detail) {
		AuditLog entry = new AuditLog();
		entry.eventAt = eventAt;
		entry.actorId = actorId;
		entry.actorEmail = actorEmail;
		entry.action = action;
		entry.resourceType = resourceType;
		entry.resourceId = resourceId;
		entry.resourceVersion = resourceVersion;
		entry.detail = detail;
		return entry;
	}

	public Long getId() {
		return id;
	}

	public LocalDateTime getEventAt() {
		return eventAt;
	}

	public Long getActorId() {
		return actorId;
	}

	public String getActorEmail() {
		return actorEmail;
	}

	public String getAction() {
		return action;
	}

	public String getResourceType() {
		return resourceType;
	}

	public String getResourceId() {
		return resourceId;
	}

	public Integer getResourceVersion() {
		return resourceVersion;
	}

	public String getDetail() {
		return detail;
	}
}
