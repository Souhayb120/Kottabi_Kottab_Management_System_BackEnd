package com.example.kottabi.config;

import com.example.kottabi.enums.Role;
import com.example.kottabi.models.Admin;
import com.example.kottabi.repositories.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the first admin on an empty database, since /api/auth/register is admin-only.
 * Runs only when no ADMIN exists and both KOTTABI_ADMIN_USERNAME and KOTTABI_ADMIN_PASSWORD are set;
 * unset them once the admin exists.
 */
@Slf4j
@Component
public class AdminBootstrap implements ApplicationRunner {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final String username;
	private final String password;

	public AdminBootstrap(
		UserRepository userRepository,
		PasswordEncoder passwordEncoder,
		@Value("${kottabi.bootstrap-admin.username:}") String username,
		@Value("${kottabi.bootstrap-admin.password:}") String password
	) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.username = username;
		this.password = password;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (userRepository.existsByRole(Role.ADMIN)) {
			return;
		}
		if (username.isBlank() || password.isBlank()) {
			log.warn("No ADMIN account exists. Set KOTTABI_ADMIN_USERNAME and KOTTABI_ADMIN_PASSWORD to create one at startup.");
			return;
		}
		if (password.length() < 8) {
			throw new IllegalStateException("KOTTABI_ADMIN_PASSWORD must contain at least 8 characters");
		}
		Admin admin = new Admin();
		admin.setUsername(username);
		admin.setPassword(passwordEncoder.encode(password));
		admin.setRole(Role.ADMIN);
		userRepository.save(admin);
		log.info("Created initial ADMIN account '{}'", username);
	}
}
