package com.example.kottabi.services.ServiceImp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.kottabi.DTO.ParticipationDTO.ParticipationRequestDTO;
import com.example.kottabi.DTO.ProgressionDTO.ProgressionRequestDTO;
import com.example.kottabi.mapper.ParticipationMapper;
import com.example.kottabi.mapper.PresenceMapper;
import com.example.kottabi.mapper.ProgressionMapper;
import com.example.kottabi.models.Admin;
import com.example.kottabi.models.Eleve;
import com.example.kottabi.models.Enseignant;
import com.example.kottabi.models.Participation;
import com.example.kottabi.models.Progression;
import com.example.kottabi.repositories.ConcourRepo;
import com.example.kottabi.repositories.EleveRepo;
import com.example.kottabi.repositories.EnseignantRepo;
import com.example.kottabi.repositories.ParticipationRepo;
import com.example.kottabi.repositories.ProgressionRepo;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

/** An enseignant writes only in their own name; an admin chooses the enseignant. */
class AccesEnseignantTest {

	private static final long MOI = 3;
	private static final long AUTRE = 5;

	private final ProgressionRepo progressionRepo = mock(ProgressionRepo.class);
	private final ProgressionMapper progressionMapper = mock(ProgressionMapper.class);
	private final EleveRepo eleveRepo = mock(EleveRepo.class);
	private final EnseignantRepo enseignantRepo = mock(EnseignantRepo.class);
	private final ProgressionServiceImpl progressions =
		new ProgressionServiceImpl(progressionRepo, progressionMapper, eleveRepo, enseignantRepo);

	private final Enseignant moi = enseignant(MOI);
	private final Enseignant autre = enseignant(AUTRE);
	private final Progression progression = new Progression();
	/** The body names the other enseignant. */
	private final ProgressionRequestDTO body = new ProgressionRequestDTO("الفاتحة", 1, 7, 4, AUTRE);

	private static Enseignant enseignant(long id) {
		Enseignant enseignant = new Enseignant();
		enseignant.setId(id);
		return enseignant;
	}

	@BeforeEach
	void setUp() {
		when(eleveRepo.findById(4L)).thenReturn(Optional.of(new Eleve()));
		when(enseignantRepo.findById(MOI)).thenReturn(Optional.of(moi));
		when(enseignantRepo.findById(AUTRE)).thenReturn(Optional.of(autre));
		when(progressionMapper.toEntity(body)).thenReturn(progression);
		when(progressionRepo.findById(9L)).thenReturn(Optional.of(progression));
	}

	@Test
	void anEnseignantRecordsInTheirOwnNameWhateverTheBodySays() {
		progressions.ajouterProgression(body, moi);

		assertEquals(moi, progression.getEnseignant());
	}

	@Test
	void anAdminChoosesTheEnseignant() {
		progression.setEnseignant(moi);

		progressions.modifierProgressionById(9, body, new Admin());

		assertEquals(autre, progression.getEnseignant());
	}

	@Test
	void anEnseignantCannotEditAnotherEnseignantsProgression() {
		progression.setEnseignant(autre);

		assertThrows(AccessDeniedException.class, () -> progressions.modifierProgressionById(9, body, moi));

		verify(progressionRepo, never()).save(any());
	}

	@Test
	void anEnseignantCannotEditAnotherEnseignantsParticipation() {
		ParticipationRepo participationRepo = mock(ParticipationRepo.class);
		Participation participation = new Participation();
		participation.setEnseignant(autre);
		when(participationRepo.findById(7L)).thenReturn(Optional.of(participation));
		ParticipationServiceImpl participations = new ParticipationServiceImpl(participationRepo, mock(ParticipationMapper.class),
			mock(PresenceMapper.class), eleveRepo, enseignantRepo, mock(ConcourRepo.class));

		assertThrows(AccessDeniedException.class,
			() -> participations.modifierParticipation(7, new ParticipationRequestDTO(15.0, "", 1, 2, 4, MOI), moi));

		verify(participationRepo, never()).save(any());
	}
}
