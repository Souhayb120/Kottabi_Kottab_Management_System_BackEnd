package com.example.kottabi.services.ServiceImp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.kottabi.DTO.ParticipationDTO.ParticipationRequestDTO;
import com.example.kottabi.DTO.PresenceDTO.PresenceRequestDTO;
import com.example.kottabi.enums.Statut;
import com.example.kottabi.mapper.ParticipationMapper;
import com.example.kottabi.mapper.PresenceMapper;
import com.example.kottabi.models.Admin;
import com.example.kottabi.models.Eleve;
import com.example.kottabi.models.Participation;
import com.example.kottabi.repositories.ConcourRepo;
import com.example.kottabi.repositories.EleveRepo;
import com.example.kottabi.repositories.EnseignantRepo;
import com.example.kottabi.repositories.ParticipationRepo;
import com.example.kottabi.repositories.PresenceRepo;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** One presence per élève per day, one result per élève per concours: duplicates get 409 and are not saved. */
class DuplicateChecksTest {

	private static final LocalDate DAY = LocalDate.of(2026, 12, 4);

	@Test
	void secondPresenceForTheSameDayIsRefused() {
		PresenceRepo presenceRepo = mock(PresenceRepo.class);
		EleveRepo eleveRepo = mock(EleveRepo.class);
		Eleve eleve = new Eleve();
		eleve.setId(4);
		when(eleveRepo.findById(4L)).thenReturn(Optional.of(eleve));
		when(presenceRepo.existsByEleveIdAndDate(4, DAY)).thenReturn(true);
		PresenceServiceImpl service = new PresenceServiceImpl(mock(PresenceMapper.class), presenceRepo, eleveRepo);

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
			() -> service.enregistrerAbsenceEleve(new PresenceRequestDTO(DAY, Statut.PRESENT, 4)));

		assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
		verify(presenceRepo, never()).save(any());
	}

	@Test
	void secondResultInTheSameConcoursIsRefused() {
		ParticipationRepo participationRepo = mock(ParticipationRepo.class);
		when(participationRepo.existsByEleveIdAndConcourId(4, 1)).thenReturn(true);
		ParticipationServiceImpl service = participationService(participationRepo);

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
			() -> service.registerParticipation(new ParticipationRequestDTO(15.0, "", 1, 1, 4, 3)));

		assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
		verify(participationRepo, never()).save(any());
	}

	@Test
	void editingAResultOntoAnotherExistingResultIsRefused() {
		ParticipationRepo participationRepo = mock(ParticipationRepo.class);
		when(participationRepo.findById(7L)).thenReturn(Optional.of(new Participation()));
		// another row (not 7) already holds élève 4 in concours 2
		when(participationRepo.existsByEleveIdAndConcourIdAndIdNot(4, 2, 7)).thenReturn(true);
		ParticipationServiceImpl service = participationService(participationRepo);

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
			() -> service.modifierParticipation(7, new ParticipationRequestDTO(15.0, "", 1, 2, 4, 3), new Admin()));

		assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
		verify(participationRepo, never()).save(any());
	}

	private static ParticipationServiceImpl participationService(ParticipationRepo participationRepo) {
		return new ParticipationServiceImpl(
			participationRepo, mock(ParticipationMapper.class), mock(PresenceMapper.class), mock(EleveRepo.class), mock(EnseignantRepo.class), mock(ConcourRepo.class));
	}
}
