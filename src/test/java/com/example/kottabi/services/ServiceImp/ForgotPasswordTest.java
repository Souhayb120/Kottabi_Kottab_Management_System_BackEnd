package com.example.kottabi.services.ServiceImp;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.kottabi.DTO.UserDTO.ResetPasswordRequest;
import com.example.kottabi.Exceptions.TooManyLoginAttemptsException;
import com.example.kottabi.config.LoginAttemptService;
import com.example.kottabi.config.PasswordGeneratorService;
import com.example.kottabi.models.Eleve;
import com.example.kottabi.repositories.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

/** "Forgot password": a code by email, valid 15 minutes, 5 tries, one email per minute. */
class ForgotPasswordTest {

	private static final Instant T0 = Instant.parse("2026-12-15T10:00:00Z");

	private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
	private final EmailService emailService = mock(EmailService.class);
	private final UserRepository repository = mock(UserRepository.class);
	private final LoginAttemptService loginAttempts = new LoginAttemptService();
	private final Eleve user = new Eleve();

	@BeforeEach
	void setUp() {
		user.setUsername("eleve.test");
		user.setEmail("eleve@x.ma");
		user.setPassword(encoder.encode("old-password"));
		user.setMustChangePassword(true);
		when(repository.findByUsername(anyString())).thenReturn(Optional.empty());
		when(repository.findByEmail(anyString())).thenReturn(Optional.empty());
		when(repository.findByUsername("eleve.test")).thenReturn(Optional.of(user));
		when(repository.findByEmail("eleve@x.ma")).thenReturn(Optional.of(user));
	}

	private UserPasswordServiceImpl at(Duration later) {
		return new UserPasswordServiceImpl(repository, encoder, new PasswordGeneratorService(), emailService, loginAttempts,
			Clock.fixed(T0.plus(later), ZoneOffset.UTC));
	}

	/** Requests a code and returns what the email carried. */
	private String requestCode(String identifier, Duration later) {
		at(later).envoyerCodeOubli(identifier);
		ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
		verify(emailService, atLeastOnce()).sendResetCode(eq("eleve@x.ma"), eq("eleve.test"), code.capture());
		return code.getValue();
	}

	private static ResetPasswordRequest reset(String identifier, String code) {
		return new ResetPasswordRequest(identifier, code, "brand-new-password");
	}

	@Test
	void unknownAccountsAndAccountsWithoutEmailAreToldAndGetNoEmail() {
		ResponseStatusException unknown = assertThrows(ResponseStatusException.class, () -> at(Duration.ZERO).envoyerCodeOubli("nobody"));
		assertEquals(HttpStatus.NOT_FOUND, unknown.getStatusCode());
		user.setEmail(null);
		ResponseStatusException noEmail = assertThrows(ResponseStatusException.class, () -> at(Duration.ZERO).envoyerCodeOubli("eleve.test"));
		assertEquals(HttpStatus.BAD_REQUEST, noEmail.getStatusCode());

		verify(emailService, never()).sendResetCode(any(), any(), any());
		verify(repository, never()).save(any());
	}

	@Test
	void theRightCodeSetsThePasswordUnlocksTheLoginAndCannotBeUsedTwice() {
		String code = requestCode("eleve@x.ma", Duration.ZERO);
		assertTrue(code.matches("\\d{6}"));
		assertNotEquals(code, user.getResetCodeHash(), "only the hash is stored");
		for (int i = 0; i < LoginAttemptService.MAX_FAILURES; i++) {
			loginAttempts.enregistrerEchec("eleve.test");
		}

		assertEquals("eleve.test", at(Duration.ofMinutes(5)).reinitialiserAvecCode(reset("eleve@x.ma", code)));

		assertTrue(encoder.matches("brand-new-password", user.getPassword()));
		assertFalse(user.isMustChangePassword());
		assertNull(user.getResetCodeHash());
		assertDoesNotThrow(() -> loginAttempts.verifierNonBloque("eleve.test"));
		assertInvalid(() -> at(Duration.ofMinutes(6)).reinitialiserAvecCode(reset("eleve.test", code)));
	}

	@Test
	void checkingTheCodeDoesNotUseItUpButAWrongOneCountsAsATry() {
		String code = requestCode("eleve.test", Duration.ZERO);
		String wrong = code.equals("000000") ? "111111" : "000000";

		assertInvalid(() -> at(Duration.ofMinutes(1)).verifierCode("eleve.test", wrong));
		assertEquals(1, user.getResetCodeAttempts());
		assertDoesNotThrow(() -> at(Duration.ofMinutes(1)).verifierCode("eleve.test", code));
		assertEquals("eleve.test", at(Duration.ofMinutes(2)).reinitialiserAvecCode(reset("eleve.test", code)));
	}

	@Test
	void anExpiredCodeIsRefused() {
		String code = requestCode("eleve.test", Duration.ZERO);

		assertInvalid(() -> at(Duration.ofMinutes(15)).reinitialiserAvecCode(reset("eleve.test", code)));
		assertTrue(encoder.matches("old-password", user.getPassword()));
	}

	@Test
	void afterFiveWrongCodesEvenTheRightOneIsRefused() {
		String code = requestCode("eleve.test", Duration.ZERO);
		String wrong = code.equals("000000") ? "111111" : "000000";
		for (int i = 0; i < UserPasswordServiceImpl.CODE_MAX_ATTEMPTS; i++) {
			assertInvalid(() -> at(Duration.ofMinutes(1)).reinitialiserAvecCode(reset("eleve.test", wrong)));
		}

		assertInvalid(() -> at(Duration.ofMinutes(1)).reinitialiserAvecCode(reset("eleve.test", code)));
		assertTrue(encoder.matches("old-password", user.getPassword()));
	}

	@Test
	void atMostOneEmailPerMinute() {
		requestCode("eleve.test", Duration.ZERO);
		at(Duration.ofSeconds(30)).envoyerCodeOubli("eleve.test");
		verify(emailService, times(1)).sendResetCode(any(), any(), any());

		at(Duration.ofSeconds(61)).envoyerCodeOubli("eleve.test");
		verify(emailService, times(2)).sendResetCode(any(), any(), any());
	}

	@Test
	void aLockedLoginDoesNotBlockTheReset() {
		for (int i = 0; i < LoginAttemptService.MAX_FAILURES; i++) {
			loginAttempts.enregistrerEchec("eleve.test");
		}
		assertThrows(TooManyLoginAttemptsException.class, () -> loginAttempts.verifierNonBloque("eleve.test"));

		String code = requestCode("eleve.test", Duration.ZERO);
		at(Duration.ofMinutes(1)).reinitialiserAvecCode(reset("eleve.test", code));

		assertDoesNotThrow(() -> loginAttempts.verifierNonBloque("eleve.test"));
	}

	private static void assertInvalid(org.junit.jupiter.api.function.Executable call) {
		ResponseStatusException ex = assertThrows(ResponseStatusException.class, call);
		assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
		assertEquals(UserPasswordServiceImpl.INVALID_CODE, ex.getReason());
	}
}
