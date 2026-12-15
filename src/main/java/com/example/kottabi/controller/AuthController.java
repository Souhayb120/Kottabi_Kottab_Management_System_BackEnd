package com.example.kottabi.controller;

import com.example.kottabi.DTO.UserDTO.AuthResponse;
import com.example.kottabi.DTO.UserDTO.ChangePasswordRequest;
import com.example.kottabi.DTO.UserDTO.ForgotPasswordRequest;
import com.example.kottabi.DTO.UserDTO.ResetPasswordRequest;
import com.example.kottabi.DTO.UserDTO.UserAuthRequest;
import com.example.kottabi.DTO.UserDTO.UserLoginDTO;
import com.example.kottabi.DTO.UserDTO.VerifyResetCodeRequest;
import com.example.kottabi.config.AuthService;
import com.example.kottabi.services.UserPasswordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;
	private final UserPasswordService userPasswordService;

	/** Creates an account of any role. Admin only: there is no public sign-up. */
	@PostMapping("/register")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<String> register(@Valid @RequestBody UserAuthRequest request) {
		authService.register(request);
		return ResponseEntity.ok("User registered successfully");
	}

	@PostMapping("/login")
	public ResponseEntity<AuthResponse> login(@Valid @RequestBody UserLoginDTO request) {
		AuthResponse response = authService.login(request);
		return ResponseEntity.ok(response);
	}

	/** Public. 202 when the code is sent, 404 for an unknown account, 400 for an account without email. */
	@PostMapping("/forgotPassword")
	public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
		userPasswordService.envoyerCodeOubli(request.getIdentifier());
		return ResponseEntity.accepted().build();
	}

	/** Public. Checks the code before the new-password step; 204 when right, 400 otherwise. */
	@PostMapping("/verifyResetCode")
	public ResponseEntity<Void> verifyResetCode(@Valid @RequestBody VerifyResetCodeRequest request) {
		userPasswordService.verifierCode(request.getIdentifier(), request.getCode());
		return ResponseEntity.noContent().build();
	}

	/** Public. Checks the emailed code, sets the new password and logs the user in. */
	@PostMapping("/resetPassword")
	public ResponseEntity<AuthResponse> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
		String username = userPasswordService.reinitialiserAvecCode(request);
		return ResponseEntity.ok(authService.login(new UserLoginDTO(username, request.getNewPassword())));
	}

	/** Changes the password of the logged-in user (taken from the token, never from the body). */
	@PatchMapping("/changePassword")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<Void> changePassword(
		Authentication authentication,
		@Valid @RequestBody ChangePasswordRequest passwordRequest
	) {
		userPasswordService.changerLeMotDePasse(authentication.getName(), passwordRequest);
		return ResponseEntity.noContent().build();
	}
}
