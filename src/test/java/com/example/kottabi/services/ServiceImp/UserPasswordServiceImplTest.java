package com.example.kottabi.services.ServiceImp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.kottabi.DTO.UserDTO.ChangePasswordRequest;
import com.example.kottabi.models.Eleve;
import com.example.kottabi.repositories.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class UserPasswordServiceImplTest {

	private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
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
		service = new UserPasswordServiceImpl(repository, encoder);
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
	void reusingTheSamePasswordIsRefused() {
		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
			() -> service.changerLeMotDePasse("eleve.test", request("generated-1", "generated-1")));

		assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
		assertTrue(user.isMustChangePassword());
		verify(repository, never()).save(any());
	}
}
