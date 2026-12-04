package com.example.kottabi.Exceptions;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/** Every error leaves the API as { timestamp, status, error, message } (validation errors: field → message). */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static ResponseEntity<Map<String, Object>> body(HttpStatusCode status, String message) {
		Map<String, Object> error = new LinkedHashMap<>();
		error.put("timestamp", LocalDateTime.now());
		error.put("status", status.value());
		HttpStatus known = HttpStatus.resolve(status.value());
		error.put("error", known != null ? known.getReasonPhrase() : "Error");
		error.put("message", message);
		return ResponseEntity.status(status).body(error);
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<Map<String, Object>> handleResourceNotFound(ResourceNotFoundException ex) {
		return body(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
		Map<String, String> errors = new HashMap<>();
		ex.getBindingResult().getFieldErrors().forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors);
	}

	/** Wrong username or password on login (otherwise Spring answers 403). */
	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<Map<String, Object>> handleAuthentication(AuthenticationException ex) {
		return body(HttpStatus.UNAUTHORIZED, "Nom d'utilisateur ou mot de passe incorrect");
	}

	/** Account temporarily locked after too many failed logins (LoginAttemptService). */
	@ExceptionHandler(TooManyLoginAttemptsException.class)
	public ResponseEntity<Map<String, Object>> handleTooManyLoginAttempts(TooManyLoginAttemptsException ex) {
		ResponseEntity<Map<String, Object>> response = body(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
		return ResponseEntity.status(response.getStatusCode())
			.header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfter().toSeconds()))
			.body(response.getBody());
	}

	/** @PreAuthorize refusals and verifierAccesEleve: keep them 403 (the catch-all below would make them 500). */
	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex) {
		return body(HttpStatus.FORBIDDEN, ex.getMessage());
	}

	/** Malformed JSON or an unknown enum value in the body (e.g. statut, niveauHifz, role). */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<Map<String, Object>> handleUnreadable(HttpMessageNotReadableException ex) {
		return body(HttpStatus.BAD_REQUEST, "Corps de requête invalide");
	}

	/** Wrong type or unknown enum value in a path variable or query parameter. */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
		return body(HttpStatus.BAD_REQUEST, "Valeur invalide pour le paramètre '" + ex.getName() + "'");
	}

	/** Constraint on a query/path parameter, e.g. size above PageLimits.MAX_SIZE: "size : ...". */
	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<Map<String, Object>> handleMethodValidation(HandlerMethodValidationException ex) {
		String message = ex.getParameterValidationResults().stream()
			.flatMap(result -> result.getResolvableErrors().stream()
				.map(error -> result.getMethodParameter().getParameterName() + " : " + error.getDefaultMessage()))
			.collect(Collectors.joining(", "));
		return body(HttpStatus.BAD_REQUEST, message);
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<Map<String, Object>> handleMissingParam(MissingServletRequestParameterException ex) {
		return body(HttpStatus.BAD_REQUEST, "Paramètre manquant : " + ex.getParameterName());
	}

	/** Enum.valueOf on user input, and similar argument checks in services. */
	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
		return body(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	/** Unique constraints. Services check presence/participation duplicates first; this covers races. */
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<Map<String, Object>> handleConflict(DataIntegrityViolationException ex) {
		String cause = String.valueOf(ex.getMostSpecificCause().getMessage());
		String message;
		if (cause.contains("uk_presence_eleve_date")) {
			message = "Une présence existe déjà pour cet élève à cette date";
		} else if (cause.contains("uk_participation_eleve_concour")) {
			message = "Cet élève a déjà un résultat dans ce concours";
		} else {
			message = "Cette valeur existe déjà (nom d'utilisateur ou email)";
		}
		return body(HttpStatus.CONFLICT, message);
	}

	/** ResponseStatusException and other exceptions that already carry their status. */
	@ExceptionHandler(ErrorResponseException.class)
	public ResponseEntity<Map<String, Object>> handleErrorResponse(ErrorResponseException ex) {
		return body(ex.getStatusCode(), ex.getBody().getDetail());
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<Map<String, Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
		return body(HttpStatus.METHOD_NOT_ALLOWED, ex.getMessage());
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<Map<String, Object>> handleNoResource(NoResourceFoundException ex) {
		return body(HttpStatus.NOT_FOUND, "Ressource introuvable");
	}

	/** Anything unexpected: log it, but don't leak internals to the client. */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String, Object>> handleUnexpected(Exception ex) {
		log.error("Unhandled exception", ex);
		return body(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne du serveur");
	}
}
