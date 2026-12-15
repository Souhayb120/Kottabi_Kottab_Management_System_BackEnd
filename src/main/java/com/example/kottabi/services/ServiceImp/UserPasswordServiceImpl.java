package com.example.kottabi.services.ServiceImp;

import com.example.kottabi.DTO.UserDTO.ChangePasswordRequest;
import com.example.kottabi.Exceptions.ResourceNotFoundException;
import com.example.kottabi.config.LoginAttemptService;
import com.example.kottabi.config.PasswordGeneratorService;
import com.example.kottabi.models.UserEntity;
import com.example.kottabi.repositories.UserRepository;
import com.example.kottabi.services.UserPasswordService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserPasswordServiceImpl implements UserPasswordService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final PasswordGeneratorService passwordGeneratorService;
	private final EmailService emailService;
	private final LoginAttemptService loginAttemptService;

	public UserPasswordServiceImpl(
		UserRepository userRepository,
		PasswordEncoder passwordEncoder,
		PasswordGeneratorService passwordGeneratorService,
		EmailService emailService,
		LoginAttemptService loginAttemptService
	) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.passwordGeneratorService = passwordGeneratorService;
		this.emailService = emailService;
		this.loginAttemptService = loginAttemptService;
	}

	@Override
	public void changerLeMotDePasse(String username, ChangePasswordRequest passwordRequest) {
		UserEntity user = userRepository
			.findByUsername(username)
			.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		if (!passwordEncoder.matches(passwordRequest.getOldPassword(), user.getPassword())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ancien mot de passe incorrect");
		}
		if (passwordRequest.getNewPassword().equals(passwordRequest.getOldPassword())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nouveau mot de passe doit être différent de l'ancien");
		}
		user.setPassword(passwordEncoder.encode(passwordRequest.getNewPassword()));
		user.setMustChangePassword(false);
		userRepository.save(user);
	}

	@Override
	@Transactional
	public void reinitialiserMotDePasse(long id) {
		UserEntity user = userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
		if (user.getEmail() == null || user.getEmail().isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce compte n'a pas d'adresse email");
		}
		String password = passwordGeneratorService.generatePassword();
		user.setPassword(passwordEncoder.encode(password));
		user.setMustChangePassword(true);
		userRepository.saveAndFlush(user);
		try {
			emailService.sendPasswordNow(user.getEmail(), user.getUsername(), password);
		} catch (MailException e) {
			// The exception rolls the new password back.
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "L'email n'a pas pu être envoyé, le mot de passe n'a pas changé", e);
		}
		// Someone who forgot their password has often locked the account too.
		loginAttemptService.enregistrerSucces(user.getUsername());
	}
}
