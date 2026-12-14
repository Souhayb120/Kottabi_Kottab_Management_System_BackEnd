package com.example.kottabi.config;

import com.example.kottabi.Exceptions.ResourceNotFoundException;
import com.example.kottabi.models.UserEntity;
import com.example.kottabi.repositories.UserRepository;
import com.example.kottabi.services.ServiceImp.PdfRapportService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserService implements UserDetailsService {

	private final UserRepository userRepository;
	private final PdfRapportService pdfRapportService;

	public UserService(UserRepository userRepository, PdfRapportService pdfRapportService) {
		this.userRepository = userRepository;
		this.pdfRapportService = pdfRapportService;
	}

	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		return userRepository
			.findByUsername(username)
			// The database ignores accents ("ádmin" finds "admin"), LoginAttemptService does not: without this,
			// each spelling would get its own five password attempts.
			.filter(user -> LoginAttemptService.key(user.getUsername()).equals(LoginAttemptService.key(username)))
			.orElseThrow(() -> new UsernameNotFoundException("User not found"));
	}

	public Page<UserEntity> findAllUsers(int page, int size) {
		Pageable pageable = PageRequest.of(page, size);

		return userRepository.findAll(pageable);
	}

	public UserEntity findUserById(long id) {
		return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found !!"));
	}

	@CacheEvict(cacheNames = {"eleves", "enseignants", "presences", "progressions", "participations", "concours"}, allEntries = true)
	public void supprimerUser(long id) {
		UserEntity user = userRepository
			.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("User not found !!"));

		pdfRapportService.supprimerRapport(id);
		userRepository.delete(user);
	}
}
