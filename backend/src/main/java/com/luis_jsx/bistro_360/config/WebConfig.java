package com.luis_jsx.bistro_360.config;

import java.util.List;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final PageableHandlerMethodArgumentResolver pageableResolver;

	public WebConfig(PageableHandlerMethodArgumentResolver pageableResolver) {
		this.pageableResolver = pageableResolver;
	}

	@Override
	public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
		resolvers.add(pageableResolver);
	}
}
