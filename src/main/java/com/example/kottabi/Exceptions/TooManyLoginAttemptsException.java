package com.example.kottabi.Exceptions;

import java.time.Duration;
import lombok.Getter;

/** Login refused because the account is temporarily locked: 429 with a Retry-After header. */
@Getter
public class TooManyLoginAttemptsException extends RuntimeException {

	private final Duration retryAfter;

	public TooManyLoginAttemptsException(Duration retryAfter) {
		super("Trop de tentatives de connexion. Réessayez dans " + Math.max(1, (retryAfter.toSeconds() + 59) / 60) + " minute(s).");
		this.retryAfter = retryAfter;
	}
}
