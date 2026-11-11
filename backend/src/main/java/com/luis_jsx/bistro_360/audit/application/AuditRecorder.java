package com.luis_jsx.bistro_360.audit.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.luis_jsx.bistro_360.audit.domain.AuditLog;
import com.luis_jsx.bistro_360.audit.domain.AuditLogRepository;

/**
 * Escritura de la bitácora (Fase 7, design §3). El registro se sincroniza al
 * commit (`afterCommit` + transacción nueva): rollback ⇒ sin entrada
 * fantasma; fallo de inserción tras el commit ⇒ `AUDIT_WRITE_FAILED` y la
 * operación confirmada no se rompe. Sin AOP: cada servicio admin llama de
 * forma explícita.
 */
@Service
public class AuditRecorder {

	static final int MAX_DETAIL_LENGTH = 1000;
	private static final int MAX_EMAIL_LENGTH = 160;
	private static final Logger log = LoggerFactory.getLogger(AuditRecorder.class);

	private final AuditLogRepository repository;
	private final TransactionTemplate requireNewTransaction;
	private final Clock clock;

	public AuditRecorder(AuditLogRepository repository, PlatformTransactionManager transactionManager, Clock clock) {
		this.repository = repository;
		this.requireNewTransaction = new TransactionTemplate(transactionManager);
		this.requireNewTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		this.clock = clock;
	}

	/** Actor implícito desde el contexto de seguridad (JWT). */
	public void record(String action, String resourceType, String resourceId, Integer resourceVersion, String detail) {
		record(CurrentActor.get(), action, resourceType, resourceId, resourceVersion, detail);
	}

	/** Actor explícito (p. ej. login, donde aún no hay autenticación). */
	public void record(CurrentActor.Actor actor, String action, String resourceType, String resourceId,
			Integer resourceVersion, String detail) {
		LocalDateTime eventAt = LocalDateTime.now(clock);
		Long actorId = actor == null ? null : actor.id();
		String actorEmail = actor == null ? "system"
				: (actor.email() == null ? "unknown" : truncate(actor.email(), MAX_EMAIL_LENGTH));
		Event event = new Event(actorId, actorEmail, upper(action), upper(resourceType), resourceId,
				resourceVersion, truncate(detail, MAX_DETAIL_LENGTH));
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					persist(event, eventAt);
				}
			});
			return;
		}
		// Sin transacción activa (bootstrap en el arranque): se graba al instante.
		persist(event, eventAt);
	}

	private void persist(Event event, LocalDateTime eventAt) {
		try {
			requireNewTransaction.executeWithoutResult(status -> repository.save(
					AuditLog.of(eventAt, event.actorId(), event.actorEmail(), event.action(),
							event.resourceType(), event.resourceId(), event.resourceVersion(), event.detail())));
		} catch (Exception ex) {
			log.warn("AUDIT_WRITE_FAILED action={} resource={}/{} actor={} detail={}",
					event.action(), event.resourceType(), event.resourceId(), event.actorEmail(), event.detail(), ex);
		}
	}

	private static String upper(String value) {
		return value == null ? null : value.toUpperCase(Locale.ROOT);
	}

	private static String truncate(String value, int maxLength) {
		if (value == null) {
			return null;
		}
		return value.length() <= maxLength ? value : value.substring(0, maxLength);
	}

	record Event(Long actorId, String actorEmail, String action, String resourceType, String resourceId,
			Integer resourceVersion, String detail) {
	}
}
