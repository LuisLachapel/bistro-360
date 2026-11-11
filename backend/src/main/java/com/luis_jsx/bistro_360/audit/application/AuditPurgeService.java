package com.luis_jsx.bistro_360.audit.application;

import java.time.Clock;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.audit.domain.AuditLogRepository;
import com.luis_jsx.bistro_360.config.AuditProperties;

/**
 * Purga de retención de `audit_log` (Fase 7, design §3): borra físicamente
 * las entradas anteriores a N días y registra en el log de aplicación la
 * cantidad purgada. La decisión de ejecución queda en la propiedad
 * `app.audit.purge-enabled`; el rango en `app.audit.retention-days`.
 */
@Service
public class AuditPurgeService {

	private static final Logger log = LoggerFactory.getLogger(AuditPurgeService.class);

	private final AuditLogRepository repository;
	private final AuditProperties properties;
	private final Clock clock;

	public AuditPurgeService(AuditLogRepository repository, AuditProperties properties, Clock clock) {
		this.repository = repository;
		this.properties = properties;
		this.clock = clock;
	}

	@Transactional
	@Scheduled(cron = "${app.audit.purge-cron:0 0 4 * * *}")
	public void purge() {
		if (!properties.purgeActive()) {
			return;
		}
		LocalDateTime cutoff = LocalDateTime.now(clock).minusDays(properties.retentionDays());
		int deleted = repository.deleteOlderThan(cutoff);
		log.info("AUDIT_PURGE deleted={} cutoff={}", deleted, cutoff);
	}
}
