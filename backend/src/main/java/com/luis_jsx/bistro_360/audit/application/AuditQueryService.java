package com.luis_jsx.bistro_360.audit.application;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.audit.domain.AuditLog;
import com.luis_jsx.bistro_360.audit.domain.AuditLogRepository;
import com.luis_jsx.bistro_360.audit.dto.AuditEntryResponse;
import com.luis_jsx.bistro_360.common.dto.PageResponse;

/**
 * Lectura paginada de la bitácora (Fase 7). Append-only: sin mutación;
 * orden fijo por `eventAt` descendente (más reciente primero).
 */
@Service
public class AuditQueryService {

	private final AuditLogRepository repository;

	public AuditQueryService(AuditLogRepository repository) {
		this.repository = repository;
	}

	@Transactional(readOnly = true)
	public PageResponse<AuditEntryResponse> list(Pageable pageable, String action, String actorEmail,
			LocalDateTime from, LocalDateTime to) {
		Page<AuditLog> page = repository.search(normalize(action), normalize(actorEmail), from, to,
				pageable);
		return new PageResponse<>(
				page.getContent().stream().map(AuditEntryResponse::from).toList(),
				page.getNumber(),
				page.getSize(),
				page.getTotalElements(),
				page.getTotalPages());
	}

	private static String normalize(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}
}
