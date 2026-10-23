package com.luis_jsx.bistro_360.auth.api;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.luis_jsx.bistro_360.auth.application.AuthService;
import com.luis_jsx.bistro_360.auth.dto.ClientInfo;
import com.luis_jsx.bistro_360.auth.dto.LoginRequest;
import com.luis_jsx.bistro_360.auth.dto.LogoutRequest;
import com.luis_jsx.bistro_360.auth.dto.MeResponse;
import com.luis_jsx.bistro_360.auth.dto.RefreshRequest;
import com.luis_jsx.bistro_360.auth.dto.TokenResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Session lifecycle")
public class AuthController {

	private static final int MAX_USER_AGENT_LENGTH = 255;
	private static final int MAX_IP_LENGTH = 45;

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/login")
	@Operation(summary = "Authenticate and create a session")
	public TokenResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
		return authService.login(request, clientInfo(httpRequest));
	}

	@PostMapping("/refresh")
	@Operation(summary = "Rotate a refresh token")
	public TokenResponse refresh(@Valid @RequestBody RefreshRequest request, HttpServletRequest httpRequest) {
		return authService.refresh(request, clientInfo(httpRequest));
	}

	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("isAuthenticated()")
	@SecurityRequirement(name = "bearerAuth")
	@Operation(summary = "Revoke the refresh token family")
	public void logout(@Valid @RequestBody LogoutRequest request, @AuthenticationPrincipal Jwt jwt) {
		authService.logout(request, userId(jwt));
	}

	@PostMapping("/logout-all")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("isAuthenticated()")
	@SecurityRequirement(name = "bearerAuth")
	@Operation(summary = "Revoke all refresh tokens for the authenticated user")
	public void logoutAll(@AuthenticationPrincipal Jwt jwt) {
		authService.logoutAll(userId(jwt));
	}

	@GetMapping("/me")
	@PreAuthorize("isAuthenticated()")
	@SecurityRequirement(name = "bearerAuth")
	@Operation(summary = "Get the authenticated user")
	public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
		return authService.me(userId(jwt));
	}

	private static Long userId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}

	private static ClientInfo clientInfo(HttpServletRequest request) {
		return new ClientInfo(truncate(request.getHeader("User-Agent"), MAX_USER_AGENT_LENGTH),
				truncate(request.getRemoteAddr(), MAX_IP_LENGTH));
	}

	private static String truncate(String value, int maxLength) {
		if (value == null || value.length() <= maxLength) {
			return value;
		}
		return value.substring(0, maxLength);
	}
}
