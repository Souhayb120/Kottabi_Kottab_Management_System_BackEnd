package com.example.kottabi.Config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.kottabi.config.UserService;
import com.example.kottabi.models.Admin;
import com.example.kottabi.repositories.UserRepository;
import com.example.kottabi.services.ServiceImp.PdfRapportService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

class UserServiceTest {

	@Test
	void anAccentedSpellingIsNotTheSameAccount() {
		Admin admin = new Admin();
		admin.setUsername("admin");
		UserRepository repository = mock(UserRepository.class);
		// what the database's accent-insensitive collation does
		when(repository.findByUsername(anyString())).thenReturn(Optional.of(admin));
		UserService service = new UserService(repository, mock(PdfRapportService.class));

		assertEquals(admin, service.loadUserByUsername("admin"));
		assertEquals(admin, service.loadUserByUsername("Admin "));
		assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("ádmin"));
	}
}
