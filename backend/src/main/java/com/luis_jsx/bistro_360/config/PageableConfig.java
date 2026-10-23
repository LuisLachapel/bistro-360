package com.luis_jsx.bistro_360.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;

@Configuration
public class PageableConfig {

	@Bean
	PageableHandlerMethodArgumentResolver pageableHandlerMethodArgumentResolver() {
		return new StrictPageableHandlerMethodArgumentResolver();
	}
}
