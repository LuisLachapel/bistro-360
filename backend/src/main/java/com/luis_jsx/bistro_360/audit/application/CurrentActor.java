package com.luis_jsx.bistro_360.audit.application;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Actor autenticado actual, resuelto del contexto de seguridad (JWT:
 * `sub` = id de usuario, claim `email`). `null` cuando no hay actor (por
 * ejemplo, bootstrap admin en el arranque; se audita como `system`).
 */
public final class CurrentActor {

	public record Actor(Long id, String email) {
	}

	private CurrentActor() {
	}

	static Actor get() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication instanceof JwtAuthenticationToken token && token.getPrincipal() instanceof Jwt jwt) {
			Long id = parseId(jwt.getSubject());
			String email = jwt.getClaimAsString("email");
			return new Actor(id, email);
		}
		return null;
	}

	private static Long parseId(String subject) {
		try {
			return subject == null ? null : Long.valueOf(subject);
		} catch (NumberFormatException ex) {
			return null;
		}
	}
}
