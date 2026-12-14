package com.example.kottabi.Config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import com.example.kottabi.controller.EleveController;
import com.example.kottabi.controller.EnseignantController;
import com.example.kottabi.controller.ParticipationController;
import com.example.kottabi.controller.PresenceController;
import com.example.kottabi.controller.ProgressionController;
import com.example.kottabi.services.EleveService;
import com.example.kottabi.services.EnseignantService;
import com.example.kottabi.services.ParticipationService;
import com.example.kottabi.services.PresenceService;
import com.example.kottabi.services.ProgressionService;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

/** The @PreAuthorize rules on /username/{username} and /eleve/{username}: an élève reads only their own data. */
class OwnDataAccessTest {

	// proxyTargetClass, as Spring Boot does: the controllers have no interface
	@Configuration
	@EnableMethodSecurity(proxyTargetClass = true)
	static class MethodSecurity {}

	private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();

	OwnDataAccessTest() {
		context.registerBean(EleveController.class, () -> new EleveController(mock(EleveService.class)));
		context.registerBean(EnseignantController.class, () -> new EnseignantController(mock(EnseignantService.class)));
		context.registerBean(PresenceController.class, () -> new PresenceController(mock(PresenceService.class)));
		context.registerBean(ProgressionController.class, () -> new ProgressionController(mock(ProgressionService.class)));
		context.registerBean(ParticipationController.class, () -> new ParticipationController(mock(ParticipationService.class)));
		context.register(MethodSecurity.class);
		context.refresh();
	}

	@AfterEach
	void tearDown() {
		SecurityContextHolder.clearContext();
		context.close();
	}

	private static void login(String username, String role) {
		SecurityContextHolder.getContext().setAuthentication(
			new UsernamePasswordAuthenticationToken(username, null, AuthorityUtils.createAuthorityList(role)));
	}

	private List<Executable> readsOfEleve(String username) {
		return List.of(
			() -> context.getBean(EleveController.class).consulterEleveByUsername(username),
			() -> context.getBean(PresenceController.class).consulterPresencesByEleve(username, 0, 10),
			() -> context.getBean(ProgressionController.class).consulterProgressionsByEleve(0, 10, username),
			() -> context.getBean(ParticipationController.class).findByEleveUsername(username, 0, 10)
		);
	}

	@Test
	void anEleveReadsOnlyTheirOwnData() {
		login("ali", "ROLE_ELEVE");

		readsOfEleve("ali").forEach(read -> assertDoesNotThrow(read));
		readsOfEleve("omar").forEach(read -> assertThrows(AccessDeniedException.class, read));
	}

	@Test
	void staffReadAnyEleve() {
		login("prof", "ROLE_ENSEIGNANT");
		readsOfEleve("ali").forEach(read -> assertDoesNotThrow(read));

		login("admin", "ROLE_ADMIN");
		readsOfEleve("ali").forEach(read -> assertDoesNotThrow(read));
	}

	@Test
	void anEnseignantReadsOnlyTheirOwnProfile() {
		EnseignantController enseignants = context.getBean(EnseignantController.class);

		login("prof", "ROLE_ENSEIGNANT");
		assertDoesNotThrow(() -> enseignants.findEnseignantByUsername("prof"));
		assertThrows(AccessDeniedException.class, () -> enseignants.findEnseignantByUsername("autre"));

		login("admin", "ROLE_ADMIN");
		assertDoesNotThrow(() -> enseignants.findEnseignantByUsername("autre"));
	}
}
