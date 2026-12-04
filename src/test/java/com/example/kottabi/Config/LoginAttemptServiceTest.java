package com.example.kottabi.Config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.kottabi.Exceptions.TooManyLoginAttemptsException;
import com.example.kottabi.config.LoginAttemptService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTest {

	/** A clock the test moves forward. */
	static final class TestClock extends Clock {
		Instant now = Instant.parse("2026-12-04T10:00:00Z");

		void advance(Duration d) { now = now.plus(d); }
		@Override public Instant instant() { return now; }
		@Override public ZoneId getZone() { return ZoneOffset.UTC; }
		@Override public Clock withZone(ZoneId zone) { return this; }
	}

	private final TestClock clock = new TestClock();
	private final LoginAttemptService service = new LoginAttemptService(clock);

	private void fail(String username, int times) {
		for (int i = 0; i < times; i++) service.enregistrerEchec(username);
	}

	@Test
	void fourFailuresDoNotLock() {
		fail("ali", LoginAttemptService.MAX_FAILURES - 1);
		assertDoesNotThrow(() -> service.verifierNonBloque("ali"));
	}

	@Test
	void fifthFailureLocksForFifteenMinutesThenUnlocks() {
		fail("ali", LoginAttemptService.MAX_FAILURES);

		TooManyLoginAttemptsException ex = assertThrows(TooManyLoginAttemptsException.class, () -> service.verifierNonBloque("ali"));
		assertEquals(LoginAttemptService.LOCK, ex.getRetryAfter());
		assertEquals("Trop de tentatives de connexion. Réessayez dans 15 minute(s).", ex.getMessage());

		clock.advance(Duration.ofMinutes(14));
		assertThrows(TooManyLoginAttemptsException.class, () -> service.verifierNonBloque("ali"));
		clock.advance(Duration.ofMinutes(1));
		assertDoesNotThrow(() -> service.verifierNonBloque("ali"));
	}

	@Test
	void lockIsPerUsernameAndIgnoresCase() {
		fail("Ali", LoginAttemptService.MAX_FAILURES);
		assertThrows(TooManyLoginAttemptsException.class, () -> service.verifierNonBloque(" ali "));
		assertDoesNotThrow(() -> service.verifierNonBloque("sara"));
	}

	@Test
	void failuresOlderThanTheWindowAreForgotten() {
		fail("ali", LoginAttemptService.MAX_FAILURES - 1);
		clock.advance(LoginAttemptService.WINDOW);
		fail("ali", 1);
		assertDoesNotThrow(() -> service.verifierNonBloque("ali"));
	}

	@Test
	void successResetsTheCount() {
		fail("ali", LoginAttemptService.MAX_FAILURES - 1);
		service.enregistrerSucces("ali");
		fail("ali", LoginAttemptService.MAX_FAILURES - 1);
		assertDoesNotThrow(() -> service.verifierNonBloque("ali"));
	}
}
