package com.example.kottabi.controller;

import com.example.kottabi.DTO.AI_DTO.AiRapportRequestDTO;
import com.example.kottabi.DTO.EleveDTO.EleveRequestDTO;
import com.example.kottabi.DTO.EleveDTO.EleveResponseDTO;
import com.example.kottabi.services.EleveService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/eleve")
public class EleveController {


	private final EleveService eleveService;

    public EleveController(EleveService eleveService) {
        this.eleveService = eleveService;
    }


    @GetMapping("/me")
	@PreAuthorize("hasRole('ELEVE')")
	public AiRapportRequestDTO getMyProfile(Authentication authentication) {
		return eleveService.me(authentication.getName());
	}


	@GetMapping("/consulterEleves")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public Page<EleveResponseDTO> consulterEleves(
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "10") int size,
		@RequestParam(defaultValue = "asc") String direction
	) {
		return eleveService.consulterEleves(page, size,direction);
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public EleveResponseDTO ajouterEleve(@Valid @RequestBody EleveRequestDTO eleve) {
		return eleveService.ajouterEleve(eleve);
	}

	@GetMapping("/countEleves")
	@PreAuthorize("hasAnyRole('ADMIN')")
	public long findEleveByUsername() {
		return eleveService.countEleve();
	}

	@GetMapping("/username/{username}")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','ELEVE')")
	public EleveResponseDTO consulterEleveByUsername(
		@PathVariable String username,
		@AuthenticationPrincipal UserDetails currentUser
	) {
		boolean isEleve = currentUser.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ELEVE"));
		if (isEleve && !currentUser.getUsername().equals(username)) {
			throw new AccessDeniedException("Vous ne pouvez consulter que vos propres données.");
		}
		return eleveService.consulterEleveByUsername(username);
	}

	@GetMapping("{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public EleveResponseDTO findEleveById(@PathVariable long id) {
		return eleveService.consulterEleveById(id);
	}

	@DeleteMapping("{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public void SupprimerEleve(@PathVariable long id) {
		eleveService.supprimerEleve(id);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public EleveResponseDTO modifierEleve(@PathVariable long id, @Valid @RequestBody EleveRequestDTO eleveRequestDTO) {
		return eleveService.editEleve(id, eleveRequestDTO);
	}
}
