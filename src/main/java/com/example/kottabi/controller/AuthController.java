package com.example.kottabi.controller;

import com.example.kottabi.DTO.UserDTO.AuthResponse;
import com.example.kottabi.DTO.UserDTO.ChangePasswordRequest;
import com.example.kottabi.DTO.UserDTO.UserAuthRequest;
import com.example.kottabi.DTO.UserDTO.UserLoginDTO;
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
