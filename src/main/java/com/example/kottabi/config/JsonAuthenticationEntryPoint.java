package com.example.kottabi.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * No token, or an invalid/expired one: 401 (Spring's default here is 403), in the same
 * { timestamp, status, error, message } shape as GlobalExceptionHandler. The frontend sends 401 to /login.
 */
@Component
public class JsonAuthenticationEntryPoint implements AuthenticationEntryPoint {

	static final String MESSAGE = "Authentification requise : jeton manquant, invalide ou expiré";

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
		throws IOException {
		response.setStatus(HttpStatus.UNAUTHORIZED.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.getWriter().write(
			"{\"timestamp\":\"" + LocalDateTime.now() + "\",\"status\":401,\"error\":\"Unauthorized\",\"message\":\"" + MESSAGE + "\"}"
		);
	}
}
