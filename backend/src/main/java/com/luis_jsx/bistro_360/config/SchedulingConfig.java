package com.luis_jsx.bistro_360.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa `@Scheduled` (job de expiración de holds/purga de idempotencia). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
