package com.luis_jsx.bistro_360.audit.api;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.luis_jsx.bistro_360.audit.application.AuditQueryService;
import com.luis_jsx.bistro_360.audit.dto.AuditEntryResponse;
import com.luis_jsx.bistro_360.common.dto.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * `GET /api/v1/admin/audit` (Fase 7): solo ADMIN; la bitácora es
 * append-only y cualquier mutación del recurso responde `405`.
 */
@RestController
@RequestMapping("/api/v1/admin/audit")
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin audit", description = "Read-only audit log")
public class AdminAuditController {

	private final AuditQueryService auditQueryService;

	public AdminAuditController(AuditQueryService auditQueryService) {
		this.auditQueryService = auditQueryService;
	}

	@GetMapping
	@Operation(summary = "List audit log entries")
	public PageResponse<AuditEntryResponse> list(
			@PageableDefault(size = 20, sort = "eventAt", direction = Sort.Direction.DESC) Pageable pageable,
			@RequestParam(required = false) String action,
			@RequestParam(required = false) String actorEmail,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to) {
		return auditQueryService.list(pageable, action, actorEmail,
				from == null ? null : LocalDateTime.from(from),
				to == null ? null : LocalDateTime.from(to));
	}
}
