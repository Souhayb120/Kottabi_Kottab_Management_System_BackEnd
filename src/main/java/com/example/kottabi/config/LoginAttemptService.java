package com.example.kottabi.config;

import com.example.kottabi.Exceptions.TooManyLoginAttemptsException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Brute-force guard for /api/auth/login: after {@link #MAX_FAILURES} failed logins on a username within
 * {@link #WINDOW}, that username is locked for {@link #LOCK} (even with the right password). Counters live in
 * memory, so they are per instance and reset on restart.
 */
@Component
public class LoginAttemptService {

	public static final int MAX_FAILURES = 5;
	public static final Duration WINDOW = Duration.ofMinutes(15);
	public static final Duration LOCK = Duration.ofMinutes(15);
	/** Above this many tracked usernames, expired entries are dropped (random usernames can't grow memory forever). */
	private static final int PURGE_ABOVE = 10_000;

	private record Attempts(int failures, Instant windowStart, Instant lockedUntil) {

		boolean expired(Instant now) {
			return lockedUntil != null ? !lockedUntil.isAfter(now) : !windowStart.plus(WINDOW).isAfter(now);
		}
	}

	private final Clock clock;
	private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

	public LoginAttemptService() {
		this(Clock.systemUTC());
	}

	public LoginAttemptService(Clock clock) {
		this.clock = clock;
	}

	/** Throws {@link TooManyLoginAttemptsException} while the username is locked. */
	public void verifierNonBloque(String username) {
		Attempts current = attempts.get(key(username));
		if (current != null && current.lockedUntil() != null) {
			Duration remaining = Duration.between(clock.instant(), current.lockedUntil());
			if (remaining.isPositive()) {
				throw new TooManyLoginAttemptsException(remaining);
			}
		}
	}

	public void enregistrerEchec(String username) {
		Instant now = clock.instant();
		if (attempts.size() > PURGE_ABOVE) {
			attempts.values().removeIf(a -> a.expired(now));
		}
		attempts.compute(key(username), (k, current) -> {
			Attempts base = current == null || current.expired(now) ? new Attempts(0, now, null) : current;
			int failures = base.failures() + 1;
			return new Attempts(failures, base.windowStart(), failures >= MAX_FAILURES ? now.plus(LOCK) : null);
		});
	}

	public void enregistrerSucces(String username) {
		attempts.remove(key(username));
	}

	private static String key(String username) {
		return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
	}
}
