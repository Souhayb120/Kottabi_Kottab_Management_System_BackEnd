package com.example.kottabi.services.ServiceImp;

import com.example.kottabi.DTO.UserDTO.ChangePasswordRequest;
import com.example.kottabi.Exceptions.ResourceNotFoundException;
import com.example.kottabi.models.UserEntity;
import com.example.kottabi.repositories.UserRepository;
import com.example.kottabi.services.UserPasswordService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserPasswordServiceImpl implements UserPasswordService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public UserPasswordServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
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
}
