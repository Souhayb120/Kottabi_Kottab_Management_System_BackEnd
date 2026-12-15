package com.example.kottabi.services.ServiceImp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.kottabi.DTO.PresenceDTO.AppelRequestDTO;
import com.example.kottabi.DTO.PresenceDTO.AppelRequestDTO.Ligne;
import com.example.kottabi.Exceptions.ResourceNotFoundException;
import com.example.kottabi.enums.Statut;
import com.example.kottabi.mapper.PresenceMapper;
import com.example.kottabi.models.Eleve;
import com.example.kottabi.models.Presence;
import com.example.kottabi.repositories.EleveRepo;
import com.example.kottabi.repositories.PresenceRepo;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** The roll call saves a whole day at once: all lines or none. */
class AppelTest {

	private static final LocalDate DAY = LocalDate.of(2026, 12, 15);

	private final PresenceRepo presenceRepo = mock(PresenceRepo.class);
	private final EleveRepo eleveRepo = mock(EleveRepo.class);
	private final PresenceServiceImpl service = new PresenceServiceImpl(mock(PresenceMapper.class), presenceRepo, eleveRepo);

	private static Eleve eleve(long id) {
		Eleve eleve = new Eleve();
		eleve.setId(id);
		return eleve;
	}

	@Test
	void unknownEleveSavesNothing() {
		when(eleveRepo.findAllById(anyCollection())).thenReturn(List.of(eleve(4)));

		assertThrows(ResourceNotFoundException.class, () -> service.faireAppel(new AppelRequestDTO(DAY,
			List.of(new Ligne(4, Statut.PRESENT), new Ligne(99, Statut.ABSENT)))));

		verify(presenceRepo, never()).saveAll(any());
	}

	@Test
	void eleveListedTwiceIsRefused() {
		ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.faireAppel(new AppelRequestDTO(DAY,
			List.of(new Ligne(4, Statut.PRESENT), new Ligne(4, Statut.ABSENT)))));

		assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
		verify(presenceRepo, never()).saveAll(any());
	}

	@Test
	@SuppressWarnings("unchecked")
	void updatesTheDaysPresenceAndCreatesTheMissingOne() {
		Eleve four = eleve(4);
		Presence existing = new Presence();
		existing.setEleve(four);
		existing.setDate(DAY);
		existing.setStatut(Statut.ABSENT);
		when(eleveRepo.findAllById(anyCollection())).thenReturn(List.of(four, eleve(5)));
		when(presenceRepo.findByDateAndEleveIdIn(any(), anyCollection())).thenReturn(List.of(existing));

		service.faireAppel(new AppelRequestDTO(DAY, List.of(new Ligne(4, Statut.PRESENT), new Ligne(5, Statut.RETARD))));

		ArgumentCaptor<List<Presence>> saved = ArgumentCaptor.forClass(List.class);
		verify(presenceRepo).saveAll(saved.capture());
		List<Presence> rows = saved.getValue();
		assertEquals(2, rows.size());
		assertSame(existing, rows.get(0));
		assertEquals(Statut.PRESENT, existing.getStatut());
		assertEquals(5, rows.get(1).getEleve().getId());
		assertEquals(DAY, rows.get(1).getDate());
		assertEquals(Statut.RETARD, rows.get(1).getStatut());
	}
}
