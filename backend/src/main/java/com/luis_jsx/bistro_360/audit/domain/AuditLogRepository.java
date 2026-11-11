package com.luis_jsx.bistro_360.audit.domain;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

	@Query("""
			SELECT a FROM AuditLog a
			WHERE (:action IS NULL OR a.action = :action)
			  AND (:actorEmail IS NULL OR a.actorEmail = :actorEmail)
			  AND (:from IS NULL OR a.eventAt >= :from)
			  AND (:to IS NULL OR a.eventAt <= :to)
			""")
	Page<AuditLog> search(@Param("action") String action, @Param("actorEmail") String actorEmail,
			@Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);

	@Modifying
	@Query("DELETE FROM AuditLog a WHERE a.eventAt < :cutoff")
	int deleteOlderThan(@Param("cutoff") LocalDateTime cutoff);
}
