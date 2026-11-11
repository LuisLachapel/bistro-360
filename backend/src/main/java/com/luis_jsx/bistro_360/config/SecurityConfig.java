package com.luis_jsx.bistro_360.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import com.luis_jsx.bistro_360.common.error.SecurityProblemWriter;

import jakarta.servlet.DispatcherType;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityProblemWriter problemWriter,
			JwtAuthenticationConverter jwtAuthenticationConverter,
			@Value("${app.docs.enabled:true}") String docsEnabled) throws Exception {
		// Rutas de documentación (Fase 7): en dev/test `app.docs.enabled=true`
		// las deja públicas; `admin` las reserva a ROLE_ADMIN (re-activación
		// en prod). Con `false` (prod default) siguen en permitAll pero
		// springdoc desactivado contesta 404 por su cuenta (nunca 401, que
		// revelaría rutas protegidas).
		List<String> docMatchers = List.of(
				"/v3/api-docs",
				"/v3/api-docs/**",
				"/swagger-ui/**",
				"/swagger-ui.html");
		boolean docsAdmin = "admin".equals(docsEnabled);
		List<String> publicMatchers = new ArrayList<>(List.of(
				"/api/v1/auth/login",
				"/api/v1/auth/refresh",
				"/api/v1/menu/**",
				"/api/v1/availability",
				"/api/v1/reservations/**",
				"/actuator/health",
				"/error"));
		if (!docsAdmin) {
			publicMatchers.addAll(docMatchers);
		}
		http
				// CORS lo maneja el filtro propio (CorsConfig) antes de la
				// seguridad; se deshabilita el configurer default de Boot.
				.cors(AbstractHttpConfigurer::disable)
				.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.formLogin(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.logout(AbstractHttpConfigurer::disable)
				.requestCache(AbstractHttpConfigurer::disable)
				.authorizeHttpRequests(authorize -> {
					authorize
							.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
							.requestMatchers(publicMatchers.toArray(String[]::new))
							.permitAll();
					if (docsAdmin) {
						// Documentación re-activada en prod: autenticada + ROLE_ADMIN.
						authorize.requestMatchers(docMatchers.toArray(String[]::new))
								.hasRole("ADMIN");
					}
					// Métricas de actuator (Fase 7): sólo ADMIN; el resto de
					// /actuator/** queda autenticado por anyRequest.
					authorize.requestMatchers("/actuator/metrics/**").hasRole("ADMIN");
					authorize.anyRequest().authenticated();
				})
				.oauth2ResourceServer(oauth2 -> oauth2
						.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
						.authenticationEntryPoint((request, response, ex) -> problemWriter.write(request, response,
								HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required")))
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint((request, response, ex) -> problemWriter.write(request, response,
								HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required"))
						.accessDeniedHandler((request, response, ex) -> problemWriter.write(request, response,
								HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied")));
		return http.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(12);
	}

	@Bean
	JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(jwt -> {
			List<String> roles = jwt.getClaimAsStringList("roles");
			if (roles == null) {
				return List.of();
			}
			return roles.stream()
					.<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
					.toList();
		});
		return converter;
	}
}
