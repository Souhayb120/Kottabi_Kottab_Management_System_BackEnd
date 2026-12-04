package com.example.kottabi.Config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.kottabi.DTO.UserDTO.UserLoginDTO;
import com.example.kottabi.Exceptions.TooManyLoginAttemptsException;
import com.example.kottabi.config.AuthService;
import com.example.kottabi.config.JwtUtil;
import com.example.kottabi.config.LoginAttemptService;
import com.example.kottabi.config.UserService;
import com.example.kottabi.models.Eleve;
import com.example.kottabi.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

/** AuthService.login: counts failures, refuses locked accounts before checking the password, returns the flag. */
class LoginFlowTest {

	private AuthenticationManager authenticationManager;
	private UserService userService;
	private AuthService authService;

	@BeforeEach
	void setUp() {
		authenticationManager = mock(AuthenticationManager.class);
		userService = mock(UserService.class);
		JwtUtil jwtUtil = mock(JwtUtil.class);
		when(jwtUtil.generateToken(any())).thenReturn("token");
		authService = new AuthService(authenticationManager, jwtUtil, userService, mock(UserRepository.class),
			mock(PasswordEncoder.class), new LoginAttemptService());
	}

	private static UserLoginDTO login(String password) {
		UserLoginDTO dto = new UserLoginDTO();
		dto.setUsername("eleve.test");
		dto.setPassword(password);
		return dto;
	}

	@Test
	void afterFiveWrongPasswordsEvenTheRightOneIsRefusedWithoutBeingChecked() {
		when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));
		for (int i = 0; i < LoginAttemptService.MAX_FAILURES; i++) {
			assertThrows(BadCredentialsException.class, () -> authService.login(login("wrong")));
		}

		assertThrows(TooManyLoginAttemptsException.class, () -> authService.login(login("right")));
		verify(authenticationManager, times(LoginAttemptService.MAX_FAILURES)).authenticate(any());
	}

	@Test
	void loginReportsWhetherThePasswordMustBeChanged() {
		Eleve created = new Eleve();
		created.setUsername("eleve.test");
		created.setMustChangePassword(true);
		when(userService.loadUserByUsername("eleve.test")).thenReturn(created);
		assertTrue(authService.login(login("generated")).isMustChangePassword());

		created.setMustChangePassword(false);
		assertFalse(authService.login(login("chosen")).isMustChangePassword());
		verify(authenticationManager, times(2)).authenticate(any());
		verify(userService, never()).loadUserByUsername("someone-else");
	}
}
