package com.example.kottabi.controller;

import jakarta.validation.constraints.Max;
import com.example.kottabi.DTO.UserDTO.UserResponseDTO;
import com.example.kottabi.config.UserService;
import com.example.kottabi.services.UserPasswordService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/user")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

	private final UserService userService;
	private final UserPasswordService userPasswordService;

	public UserController(UserService userService, UserPasswordService userPasswordService) {
		this.userService = userService;
		this.userPasswordService = userPasswordService;
	}

	@GetMapping
	public Page<UserResponseDTO> findAllUsers(
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "10") @Max(PageLimits.MAX_SIZE) int size
	) {
		return userService.findAllUsers(page, size).map(UserResponseDTO::from);
	}

	@GetMapping("{id}")
	public UserResponseDTO findUserById(@PathVariable long id) {
		return UserResponseDTO.from(userService.findUserById(id));
	}

	/** Forgotten password: emails a new generated one. */
	@PostMapping("{id}/resetPassword")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void reinitialiserMotDePasse(@PathVariable long id) {
		userPasswordService.reinitialiserMotDePasse(id);
	}

	@DeleteMapping("{id}")
	public void supprimerUser(@PathVariable long id, Authentication authentication) {
		if (userService.findUserById(id).getUsername().equals(authentication.getName())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vous ne pouvez pas supprimer votre propre compte.");
		}
		userService.supprimerUser(id);
	}
}
