package com.example.kottabi.services.ServiceImp;

import com.example.kottabi.DTO.UserDTO.ChangePasswordRequest;
import com.example.kottabi.DTO.UserDTO.ResetPasswordRequest;
import com.example.kottabi.Exceptions.ResourceNotFoundException;
import com.example.kottabi.config.LoginAttemptService;
import com.example.kottabi.config.PasswordGeneratorService;
import com.example.kottabi.models.UserEntity;
import com.example.kottabi.repositories.UserRepository;
import com.example.kottabi.services.UserPasswordService;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserPasswordServiceImpl implements UserPasswordService {

	static final Duration CODE_VALIDITY = Duration.ofMinutes(15);
	/** At most one code email per account per minute. */
	static final Duration CODE_RESEND_DELAY = Duration.ofMinutes(1);
	static final int CODE_MAX_ATTEMPTS = 5;
	static final String INVALID_CODE = "Code invalide ou expiré";
	static final String NO_ACCOUNT = "Aucun compte avec ce nom d'utilisateur ou cet email";
	static final String NO_EMAIL = "Ce compte n'a pas d'adresse email";

	private static final SecureRandom RANDOM = new SecureRandom();
	private final Clock clock;

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final PasswordGeneratorService passwordGeneratorService;
	private final EmailService emailService;
	private final LoginAttemptService loginAttemptService;

	@Autowired
	public UserPasswordServiceImpl(
		UserRepository userRepository,
		PasswordEncoder passwordEncoder,
		PasswordGeneratorService passwordGeneratorService,
		EmailService emailService,
		LoginAttemptService loginAttemptService
	) {
		this(userRepository, passwordEncoder, passwordGeneratorService, emailService, loginAttemptService, Clock.systemUTC());
	}

	UserPasswordServiceImpl(
		UserRepository userRepository,
		PasswordEncoder passwordEncoder,
		PasswordGeneratorService passwordGeneratorService,
		EmailService emailService,
		LoginAttemptService loginAttemptService,
		Clock clock
	) {
		this.clock = clock;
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

	@Override
	public void envoyerCodeOubli(String identifier) {
		UserEntity user = trouver(identifier)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, NO_ACCOUNT));
		if (user.getEmail() == null || user.getEmail().isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, NO_EMAIL);
		}
		Instant now = clock.instant();
		if (user.getResetCodeExpiresAt() != null && now.isBefore(user.getResetCodeExpiresAt().minus(CODE_VALIDITY).plus(CODE_RESEND_DELAY))) {
			return;
		}
		String code = "%06d".formatted(RANDOM.nextInt(1_000_000));
		user.setResetCodeHash(passwordEncoder.encode(code));
		user.setResetCodeExpiresAt(now.plus(CODE_VALIDITY));
		user.setResetCodeAttempts(0);
		userRepository.save(user);
		emailService.sendResetCode(user.getEmail(), user.getUsername(), code);
	}

	@Override
	public void verifierCode(String identifier, String code) {
		codeValide(identifier, code);
	}

	@Override
	public String reinitialiserAvecCode(ResetPasswordRequest request) {
		UserEntity user = codeValide(request.getIdentifier(), request.getCode());
		user.setPassword(passwordEncoder.encode(request.getNewPassword()));
		user.setMustChangePassword(false);
		effacerCode(user);
		userRepository.save(user);
		loginAttemptService.enregistrerSucces(user.getUsername());
		return user.getUsername();
	}

	/** The account whose code this is; a wrong code counts as a try. Throws 400 INVALID_CODE otherwise. */
	private UserEntity codeValide(String identifier, String code) {
		UserEntity user = trouver(identifier)
			.filter(u -> u.getResetCodeHash() != null && clock.instant().isBefore(u.getResetCodeExpiresAt()))
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, INVALID_CODE));

		if (!passwordEncoder.matches(code, user.getResetCodeHash())) {
			user.setResetCodeAttempts(user.getResetCodeAttempts() + 1);
			if (user.getResetCodeAttempts() >= CODE_MAX_ATTEMPTS) {
				effacerCode(user);
			}
			userRepository.save(user);
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, INVALID_CODE);
		}
		return user;
	}

	/** By username, else by email. Same accent rule as UserService.loadUserByUsername. */
	private Optional<UserEntity> trouver(String identifier) {
		String key = LoginAttemptService.key(identifier);
		return userRepository.findByUsername(identifier.trim())
			.filter(u -> LoginAttemptService.key(u.getUsername()).equals(key))
			.or(() -> userRepository.findByEmail(identifier.trim())
				.filter(u -> LoginAttemptService.key(u.getEmail()).equals(key)));
	}

	private static void effacerCode(UserEntity user) {
		user.setResetCodeHash(null);
		user.setResetCodeExpiresAt(null);
		user.setResetCodeAttempts(0);
	}
}
