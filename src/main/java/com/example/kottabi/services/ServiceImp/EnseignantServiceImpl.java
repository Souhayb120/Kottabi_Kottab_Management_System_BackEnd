package com.example.kottabi.services.ServiceImp;

import com.example.kottabi.DTO.EnseignantDTO.EnseignantRequestDTO;
import com.example.kottabi.DTO.EnseignantDTO.EnseignantResponseDTO;
import com.example.kottabi.Exceptions.ResourceNotFoundException;
import com.example.kottabi.config.PasswordGeneratorService;
import com.example.kottabi.mapper.EnseignantMapper;
import com.example.kottabi.models.Enseignant;
import com.example.kottabi.repositories.EnseignantRepo;
import com.example.kottabi.services.EnseignantService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class EnseignantServiceImpl implements EnseignantService {

	private final PasswordEncoder passwordEncoder;
	private final EmailService emailService;
	private final EnseignantRepo enseignantRepo;
	private final EnseignantMapper enseignantMapper;
	private final PasswordGeneratorService passwordGeneratorService;

	public EnseignantServiceImpl(
            PasswordEncoder passwordEncoder, EmailService emailService, EnseignantRepo enseignantRepo,
            EnseignantMapper enseignantMapper,
            PasswordGeneratorService passwordGeneratorService
	) {
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.enseignantRepo = enseignantRepo;
		this.enseignantMapper = enseignantMapper;
		this.passwordGeneratorService = passwordGeneratorService;
	}

	@CacheEvict(cacheNames = {"enseignants", "progressions", "participations", "concours"}, allEntries = true)
	@Override
	public EnseignantResponseDTO ajouterEnseignant(EnseignantRequestDTO dto) {
		Enseignant enseignant = enseignantMapper.toEntity(dto);
		enseignant.setPassword(passwordGeneratorService.generatePassword());
		emailService.sendPassword(enseignant.getEmail(),enseignant.getPassword());
		enseignant.setPassword(passwordEncoder.encode(enseignant.getPassword()));
		Enseignant saved = enseignantRepo.save(enseignant);
		EnseignantResponseDTO enseignantResponseDTO = enseignantMapper.toDTO(saved);
		return enseignantResponseDTO;
	}

	@CacheEvict(cacheNames = {"enseignants", "progressions", "participations", "concours"}, allEntries = true)
	@Override
	public EnseignantResponseDTO editEnseignant(long id, EnseignantRequestDTO enseignantRequestDTO) {
		Enseignant enseignant = enseignantRepo
			.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Enseignant not found !!"));

		enseignant.setUsername(enseignantRequestDTO.getUsername());

		enseignant.setPrenom(enseignantRequestDTO.getPrenom());

		enseignant.setNom(enseignantRequestDTO.getNom());

		enseignant.setTel(enseignantRequestDTO.getTel());
		enseignant.setEmail(enseignantRequestDTO.getEmail());

		enseignant.setSpecialite(enseignantRequestDTO.getSpecialite());

		enseignant.setDescription(enseignantRequestDTO.getDescription());
		return enseignantMapper.toDTO(enseignantRepo.save(enseignant));
	}

	@CacheEvict(cacheNames = {"enseignants", "progressions", "participations", "concours"}, allEntries = true)
	@Override
	public void supprimerEnseignant(long id) {
		Enseignant enseignant = enseignantRepo
			.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Enseignant not found !!"));

		enseignantRepo.delete(enseignant);
	}

	@Override
	public long countEnseignant() {
		return enseignantRepo.count();
	}

	@Cacheable(value = "enseignants", key = "'id:' + #id")
	@Override
	public EnseignantResponseDTO consulterEnseignantById(long id) {
		Enseignant enseignant = enseignantRepo
			.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Enseignant not found !!"));

		return enseignantMapper.toDTO(enseignant);
	}

	@Cacheable(value = "enseignants", key = "'username:' + #username")
	@Override
	public EnseignantResponseDTO consulterEnseignantByUsername(String username) {
		Enseignant enseignant = enseignantRepo
			.findByUsername(username)
			.orElseThrow(() -> new ResourceNotFoundException("Enseignant not found !!"));

		return enseignantMapper.toDTO(enseignant);
	}

	@Cacheable(value = "enseignants", key = "'specialite:' + #specialite + '-' + #page + '-' + #size")
	@Override
	public Page<EnseignantResponseDTO> consulterEnseignantBySpecialite(String specialite, int page, int size) {
		Pageable pageable = PageRequest.of(page, size);

		Page<Enseignant> enseignants = enseignantRepo.findBySpecialite(specialite, pageable);

		return enseignants.map(enseignantMapper::toDTO);
	}

	@Cacheable(value = "enseignants", key = "'page:' + #pageNumber + '-' + #pageSize")
	@Override
	public Page<EnseignantResponseDTO> consulterEnseignants(int pageNumber, int pageSize) {
		Pageable pageable = PageRequest.of(pageNumber, pageSize);

		Page<Enseignant> enseignants = enseignantRepo.findAll(pageable);

		return enseignants.map(enseignant -> enseignantMapper.toDTO(enseignant));
	}
}
