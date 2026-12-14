package com.example.kottabi.controller;

import jakarta.validation.constraints.Max;
import com.example.kottabi.DTO.ProgressionDTO.ProgressionRequestDTO;
import com.example.kottabi.DTO.ProgressionDTO.ProgressionResponseDTO;
import com.example.kottabi.models.UserEntity;
import com.example.kottabi.services.ProgressionService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/progressions")
public class ProgressionController {

	private final ProgressionService progressionService;

	public ProgressionController(ProgressionService progressionService) {
		this.progressionService = progressionService;
	}


	@PostMapping
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public ProgressionResponseDTO ajouterProgression(
		@Valid @RequestBody ProgressionRequestDTO progressionRequestDTO,
		@AuthenticationPrincipal UserEntity currentUser
	) {
		return progressionService.ajouterProgression(progressionRequestDTO, currentUser);
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public Page<ProgressionResponseDTO> consulterProgressions(
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "10") @Max(PageLimits.MAX_SIZE) int size
	) {
		return progressionService.consulterProgressions(page, size);
	}

	@GetMapping("/eleve/{username}")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT') or (hasRole('ELEVE') and #username == authentication.name)")
	public Page<ProgressionResponseDTO> consulterProgressionsByEleve(
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "10") @Max(PageLimits.MAX_SIZE) int size,
		@PathVariable String username
	) {
		return progressionService.consulterProgressionByEleveUserName(username,page,size);
	}


	@GetMapping("/enseignant/{username}")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public Page<ProgressionResponseDTO> consulterProgressionsByEnseignant(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") @Max(PageLimits.MAX_SIZE) int size,
			@PathVariable String username
	) {
		return progressionService.consulterProgressionByEnseignantUserName(username,page,size);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public ProgressionResponseDTO modifierProgression(
		@PathVariable long id,
		@Valid @RequestBody ProgressionRequestDTO progressionRequestDTO,
		@AuthenticationPrincipal UserEntity currentUser
	) {
		return progressionService.modifierProgressionById(id, progressionRequestDTO, currentUser);
	}


	@GetMapping("/recentProgressions")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public Page<ProgressionResponseDTO> recentProgressions(@RequestParam(defaultValue = "0") int page,
								   @RequestParam(defaultValue = "6") @Max(PageLimits.MAX_SIZE) int size){

		return progressionService.getRecentProgressions(page,size);
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public void supprimerProgression(@PathVariable long id) {
		progressionService.supprimerProgression(id);
	}
}
