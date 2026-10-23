package com.luis_jsx.bistro_360.config.settings;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SettingsClockConfig {

	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}
}
