package com.example.kottabi.config;

import com.example.kottabi.DTO.UserDTO.AuthResponse;
import com.example.kottabi.DTO.UserDTO.UserAuthRequest;
import com.example.kottabi.DTO.UserDTO.UserLoginDTO;
import com.example.kottabi.enums.Role;
import com.example.kottabi.models.Admin;
import com.example.kottabi.models.Eleve;
import com.example.kottabi.models.Enseignant;
import com.example.kottabi.models.UserEntity;
import com.example.kottabi.repositories.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {


	private final AuthenticationManager authenticationManager;

	private final JwtUtil jwtUtil;


	private final UserService userDetailsService;

	private final UserRepository userRepository;

	private final PasswordEncoder passwordEncoder;

	private final LoginAttemptService loginAttemptService;

    public AuthService(AuthenticationManager authenticationManager, JwtUtil jwtUtil, UserService userDetailsService, UserRepository userRepository, PasswordEncoder passwordEncoder, LoginAttemptService loginAttemptService) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.loginAttemptService = loginAttemptService;
    }

	@CacheEvict(cacheNames = {"eleves", "enseignants", "presences", "progressions", "participations", "concours"}, allEntries = true)
    public void register(UserAuthRequest request) {
		Eleve eleve = new Eleve();
		Enseignant enseignant = new Enseignant();
		Admin admin = new Admin();
		switch (request.getRole().name()) {
			case "ELEVE" -> {
				eleve.setUsername(request.getUsername());
				eleve.setRole(Role.ELEVE);
				eleve.setPassword(passwordEncoder.encode(request.getPassword()));
				eleve.setMustChangePassword(true);
				eleve.setPrenom(request.getPrenom());
				eleve.setNom(request.getNom());
				eleve.setDateNaissance(request.getDateNaissance());
				eleve.setTel(request.getTel());
				eleve.setEmail(request.getEmail());
				userRepository.save(eleve);
			}
			case "ADMIN" -> {
				admin.setUsername(request.getUsername());
				admin.setNom(request.getNom());
				admin.setPrenom(request.getPrenom());
				admin.setEmail(request.getEmail());
				admin.setTel(request.getTel());
				admin.setPassword(passwordEncoder.encode(request.getPassword()));
				admin.setMustChangePassword(true);
				admin.setRole(Role.ADMIN);
				userRepository.save(admin);
			}
			case "ENSEIGNANT" -> {
				enseignant.setUsername(request.getUsername());
				enseignant.setNom(request.getNom());
				enseignant.setPrenom(request.getPrenom());
				enseignant.setEmail(request.getEmail());
				enseignant.setTel(request.getTel());
				enseignant.setPassword(passwordEncoder.encode(request.getPassword()));
				enseignant.setMustChangePassword(true);
				enseignant.setRole(Role.ENSEIGNANT);
				enseignant.setSpecialite(request.getSpecialite());
				enseignant.setDescription(request.getDescription());
				userRepository.save(enseignant);
			}
		}
	}

	public AuthResponse login(UserLoginDTO request) {
		loginAttemptService.verifierNonBloque(request.getUsername());
		try {
			authenticationManager.authenticate(
				new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
			);
		} catch (AuthenticationException e) {
			loginAttemptService.enregistrerEchec(request.getUsername());
			throw e;
		}
		loginAttemptService.enregistrerSucces(request.getUsername());

		UserDetails user = userDetailsService.loadUserByUsername(request.getUsername());

		String token = jwtUtil.generateToken(user);
		boolean mustChangePassword = user instanceof UserEntity entity && entity.isMustChangePassword();
		return new AuthResponse(token, mustChangePassword);
	}
}
