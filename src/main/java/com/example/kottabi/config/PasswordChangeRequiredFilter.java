package com.example.kottabi.config;

import com.example.kottabi.models.UserEntity;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * An account created with a generated password (mustChangePassword) may only call
 * PATCH /api/auth/changePassword: everything else gets 403 with code PASSWORD_CHANGE_REQUIRED,
 * which the frontend turns into a redirect to /change-password. Runs right after JwtAuthFilter
 * (not a @Component, so Spring Boot does not also register it as a plain servlet filter).
 */
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {

	public static final String CODE = "PASSWORD_CHANGE_REQUIRED";
	static final String CHANGE_PASSWORD_PATH = "/api/auth/changePassword";

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
		throws ServletException, IOException {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth != null && auth.getPrincipal() instanceof UserEntity user && user.isMustChangePassword()
			&& !isPasswordChange(request)) {
			response.setStatus(HttpStatus.FORBIDDEN.value());
			response.setContentType(MediaType.APPLICATION_JSON_VALUE);
			response.setCharacterEncoding(StandardCharsets.UTF_8.name());
			response.getWriter().write(
				"{\"timestamp\":\"" + LocalDateTime.now() + "\",\"status\":403,\"error\":\"Forbidden\",\"code\":\"" + CODE
					+ "\",\"message\":\"Vous devez changer votre mot de passe avant de continuer\"}"
			);
			return;
		}
		chain.doFilter(request, response);
	}

	private static boolean isPasswordChange(HttpServletRequest request) {
		return "PATCH".equals(request.getMethod()) && CHANGE_PASSWORD_PATH.equals(request.getRequestURI());
	}
}
