package com.example.kottabi.controller;

import jakarta.validation.constraints.Max;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import com.example.kottabi.DTO.PresenceDTO.AppelRequestDTO;
import org.springframework.format.annotation.DateTimeFormat;
import com.example.kottabi.enums.Statut;
import com.example.kottabi.DTO.PresenceDTO.PresenceRequestDTO;
import com.example.kottabi.DTO.PresenceDTO.PresenceResponseDTO;
import com.example.kottabi.services.PresenceService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/presence")
public class PresenceController {

	private final PresenceService presenceService;

	public PresenceController(PresenceService presenceService) {
		this.presenceService = presenceService;
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public PresenceResponseDTO enregistrerAbsenceEleve(@Valid @RequestBody PresenceRequestDTO presenceRequestDTO) {
		return presenceService.enregistrerAbsenceEleve(presenceRequestDTO);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public void modifierAbsenceStatut(@PathVariable long id, @RequestParam String statut) {
		presenceService.modifierAbsenceStatut(id, statut);
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public void supprimerAbsence(@PathVariable long id) {
		presenceService.supprimerAbsence(id);
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public Page<PresenceResponseDTO> consulterLesAbsences(
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "10") @Max(PageLimits.MAX_SIZE) int size
	) {
		return presenceService.consulterLesAbsences(page, size);
	}

	@GetMapping("/eleve/{username}")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT') or (hasRole('ELEVE') and #username == authentication.name)")
	public Page<PresenceResponseDTO> consulterPresencesByEleve(
		@PathVariable String username,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "10") @Max(PageLimits.MAX_SIZE) int size
	) {
		return presenceService.consulterPresencesByEleve(username, page, size);
	}

	/** The roll call of a day: every presence recorded on that date. */
	@GetMapping("/appel")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public List<PresenceResponseDTO> consulterAppel(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
		return presenceService.consulterAppel(date);
	}

	/** Saves a day's roll call in one transaction: creates or updates each line; an unknown élève saves nothing (404). */
	@PutMapping("/appel")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public List<PresenceResponseDTO> faireAppel(@Valid @RequestBody AppelRequestDTO appel) {
		return presenceService.faireAppel(appel);
	}

	/** All statut counts in one request. */
	@GetMapping("/counts")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public Map<Statut, Long> compterParStatut() {
		return presenceService.compterParStatut();
	}





    @GetMapping("/Recent6Presence")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
    public Page<PresenceResponseDTO> consulterPresencesDuJour(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") @Max(PageLimits.MAX_SIZE) int size
    ) {
        return presenceService.getCurrentDayPresence(page ,size);
    }


    @GetMapping("/filterPresence")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
    public Page<PresenceResponseDTO> filterPresenceByStatut(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") @Max(PageLimits.MAX_SIZE) int size,
            @RequestParam String statut
    ) {
        return presenceService.getPresenceByStatut(statut , page , size);
    }
}
