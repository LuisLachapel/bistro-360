package com.luis_jsx.bistro_360.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Registro central de propiedades tipadas transversales (Fase 7). */
@Configuration
@EnableConfigurationProperties({ RateLimitProperties.class, CorsProperties.class, AuditProperties.class })
public class HardeningPropertiesConfig {
}
