package com.luis_jsx.bistro_360.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Política de retención de la bitácora (Fase 7, runbook). Default del plan:
 * 90 días; la purga programada corre habilitada por defecto.
 */
@ConfigurationProperties(prefix = "app.audit")
public record AuditProperties(Integer retentionDays, Boolean purgeEnabled) {

	public AuditProperties {
		if (retentionDays == null) {
			retentionDays = 90;
		}
		if (retentionDays < 1) {
			throw new IllegalStateException("app.audit retention-days must be a positive integer");
		}
		if (purgeEnabled == null) {
			purgeEnabled = Boolean.TRUE;
		}
	}

	public boolean purgeActive() {
		return Boolean.TRUE.equals(purgeEnabled);
	}
}
