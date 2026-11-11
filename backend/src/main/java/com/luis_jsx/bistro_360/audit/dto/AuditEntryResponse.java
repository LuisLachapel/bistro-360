package com.luis_jsx.bistro_360.audit.dto;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import com.luis_jsx.bistro_360.audit.domain.AuditLog;

/** Entrada de auditoría del API `GET /api/v1/admin/audit` (sin datos sensibles). */
public record AuditEntryResponse(
		Long id,
		OffsetDateTime eventAt,
		Long actorId,
		String actorEmail,
		String action,
		String resourceType,
		String resourceId,
		Integer resourceVersion,
		String detail) {

	public static AuditEntryResponse from(AuditLog entry) {
		return new AuditEntryResponse(
				entry.getId(),
				entry.getEventAt().atOffset(ZoneOffset.UTC),
				entry.getActorId(),
				entry.getActorEmail(),
				entry.getAction(),
				entry.getResourceType(),
				entry.getResourceId(),
				entry.getResourceVersion(),
				entry.getDetail());
	}
}
