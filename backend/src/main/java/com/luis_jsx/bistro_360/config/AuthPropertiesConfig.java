package com.luis_jsx.bistro_360.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({ JwtProperties.class, AdminProperties.class })
public class AuthPropertiesConfig {
}
