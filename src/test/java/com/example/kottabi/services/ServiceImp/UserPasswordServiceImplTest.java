package com.example.kottabi.services.ServiceImp;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.kottabi.DTO.UserDTO.ChangePasswordRequest;
import com.example.kottabi.config.LoginAttemptService;
import com.example.kottabi.config.PasswordGeneratorService;
import com.example.kottabi.models.Eleve;
import com.example.kottabi.repositories.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailSendException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class UserPasswordServiceImplTest {

	private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
	private final EmailService emailService = mock(EmailService.class);
	private final LoginAttemptService loginAttempts = new LoginAttemptService();
	private UserRepository repository;
	private UserPasswordServiceImpl service;
	private Eleve user;

	@BeforeEach
	void setUp() {
		user = new Eleve();
		user.setUsername("eleve.test");
		user.setPassword(encoder.encode("generated-1"));
		user.setMustChangePassword(true);
		repository = mock(UserRepository.class);
		when(repository.findByUsername("eleve.test")).thenReturn(Optional.of(user));
		service = new UserPasswordServiceImpl(repository, encoder, new PasswordGeneratorService(), emailService, loginAttempts);
	}

	private static ChangePasswordRequest request(String oldPassword, String newPassword) {
		ChangePasswordRequest r = new ChangePasswordRequest();
		r.setOldPassword(oldPassword);
		r.setNewPassword(newPassword);
		return r;
	}

	@Test
	void changingThePasswordClearsTheFlag() {
		service.changerLeMotDePasse("eleve.test", request("generated-1", "my-own-password"));

		assertFalse(user.isMustChangePassword());
		assertTrue(encoder.matches("my-own-password", user.getPassword()));
		verify(repository).save(user);
	}

	@Test
	void resetEmailsTheNewPasswordForcesAChangeAndUnlocksTheLogin() {
		user.setEmail("eleve@x.ma");
		user.setMustChangePassword(false);
		when(repository.findById(4L)).thenReturn(Optional.of(user));
		for (int i = 0; i < LoginAttemptService.MAX_FAILURES; i++) {
			loginAttempts.enregistrerEchec("eleve.test");
		}

		service.reinitialiserMotDePasse(4);

		ArgumentCaptor<String> sent = ArgumentCaptor.forClass(String.class);
		verify(emailService).sendPasswordNow(eq("eleve@x.ma"), eq("eleve.test"), sent.capture());
		assertTrue(encoder.matches(sent.getValue(), user.getPassword()));
		assertTrue(user.isMustChangePassword());
		assertDoesNotThrow(() -> loginAttempts.verifierNonBloque("eleve.test"));
	}

	/** The exception is what rolls the transaction back, so the old password keeps working. */
	@Test
	void resetFailsWhenTheEmailCannotBeSent() {
		user.setEmail("eleve@x.ma");
		when(repository.findById(4L)).thenReturn(Optional.of(user));
		doThrow(new MailSendException("down")).when(emailService).sendPasswordNow(any(), any(), any());

		ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.reinitialiserMotDePasse(4));

		assertEquals(HttpStatus.BAD_GATEWAY, ex.getStatusCode());
	}

	@Test
	void reusingTheSamePasswordIsRefused() {
		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
			() -> service.changerLeMotDePasse("eleve.test", request("generated-1", "generated-1")));

		assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
		assertTrue(user.isMustChangePassword());
		verify(repository, never()).save(any());
	}
}
