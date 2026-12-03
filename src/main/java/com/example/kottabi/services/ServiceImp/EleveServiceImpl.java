package com.example.kottabi.services.ServiceImp;

import com.example.kottabi.DTO.AI_DTO.AiRapportRequestDTO;
import com.example.kottabi.DTO.EleveDTO.EleveRequestDTO;
import com.example.kottabi.DTO.EleveDTO.EleveResponseDTO;
import com.example.kottabi.Exceptions.ResourceNotFoundException;
import com.example.kottabi.config.PasswordGeneratorService;
import com.example.kottabi.mapper.EleveMapper;
import com.example.kottabi.mapper.ParticipationMapper;
import com.example.kottabi.mapper.PresenceMapper;
import com.example.kottabi.mapper.ProgressionMapper;
import com.example.kottabi.models.Eleve;
import com.example.kottabi.repositories.EleveRepo;
import com.example.kottabi.services.EleveService;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EleveServiceImpl implements EleveService {

	private final ProgressionMapper progressionMapper;
	private final ParticipationMapper participationMapper;
	private final PresenceMapper presenceMapper;
	private final EleveRepo eleveRepo;
	private final EleveMapper eleveMapper;
	private final PasswordGeneratorService passwordGeneratorService;
	private final EmailService emailService;
	private final PasswordEncoder passwordEncoder;

	public EleveServiceImpl(
		ProgressionMapper progressionMapper,
		ParticipationMapper participationMapper,
		PresenceMapper presenceMapper,
		EleveRepo eleveRepo,
		EleveMapper eleveMapper,
		PasswordGeneratorService passwordGeneratorService,
		EmailService emailService,
		PasswordEncoder passwordEncoder
	) {
		this.progressionMapper = progressionMapper;
		this.participationMapper = participationMapper;
		this.presenceMapper = presenceMapper;
		this.eleveRepo = eleveRepo;
		this.eleveMapper = eleveMapper;
		this.passwordGeneratorService = passwordGeneratorService;
		this.emailService = emailService;
		this.passwordEncoder = passwordEncoder;
	}

	@CacheEvict(cacheNames = {"eleves", "presences", "progressions", "participations", "concours"}, allEntries = true)
	@Override
	public EleveResponseDTO ajouterEleve(EleveRequestDTO dto) {
		Eleve eleve = eleveMapper.toEntity(dto);
		String password = passwordGeneratorService.generatePassword();
		eleve.setPassword(passwordEncoder.encode(password));
		Eleve saved = eleveRepo.save(eleve);
		// Email only once the account exists (a duplicate username used to get an email anyway).
		emailService.sendPassword(saved.getEmail(), password);
		return eleveMapper.toDTO(saved);
	}

	@CacheEvict(cacheNames = {"eleves", "presences", "progressions", "participations", "concours"}, allEntries = true)
	@Override
	public EleveResponseDTO editEleve(long id, EleveRequestDTO eleve) {
		Eleve eleve1 = eleveRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Élève introuvable"));
		eleve1.setUsername(eleve.getUsername());
		eleve1.setTel(eleve.getTel());
		eleve1.setDateNaissance(eleve.getDateNaissance());
		eleve1.setPrenom(eleve.getPrenom());
		eleve1.setNom(eleve.getNom());
		eleve1.setEmail(eleve.getEmail());
		// Password is not editable here (it was being overwritten with null).
		return eleveMapper.toDTO(eleveRepo.save(eleve1));
	}

	@CacheEvict(cacheNames = {"eleves", "presences", "progressions", "participations", "concours"}, allEntries = true)
	@Override
	public void supprimerEleve(long id) {
		Eleve eleve = eleveRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("eleve not found !!"));
		if (eleve != null) {
			eleveRepo.delete(eleve);
		} else {
			System.out.println("Eleve Not Found !!");
		}
	}

	@Cacheable(value = "eleves", key = "'id:' + #id")
	@Override
	public EleveResponseDTO consulterEleveById(long id) {
		Eleve eleve = eleveRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("eleve not found !!"));
		EleveResponseDTO eleveResponseDTO = eleveMapper.toDTO(eleve);

		return eleveResponseDTO;
	}

	@Cacheable(value = "eleves", key = "'username:' + #username")
	@Override
	public EleveResponseDTO consulterEleveByUsername(String username) {
		Eleve eleve = eleveRepo.findByUsername(username).orElseThrow(() -> new ResourceNotFoundException("eleve not found !!"));
		return eleveMapper.toDTO(eleve);
	}

	@Cacheable(value = "eleves", key = "'page:' + #page + '-' + #size + '-' + #direction")
	@Override
	public Page<EleveResponseDTO> consulterEleves(int page, int size , String direction) {
		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromOptionalString(direction).orElse(Sort.Direction.ASC), "id"));
		Page<Eleve> eleves = eleveRepo.findAll(pageable);
		return eleves.map(eleve -> eleveMapper.toDTO(eleve));
	}

	@Override
	public long countEleve() {
		return eleveRepo.count();
	}

	@Override
	@Transactional(readOnly = true)
	public AiRapportRequestDTO me(String username) {
		Eleve eleve = eleveRepo.findByUsername(username)
				.orElseThrow(() -> new ResourceNotFoundException("Élève introuvable"));

		AiRapportRequestDTO profile = new AiRapportRequestDTO();
		profile.setNom(eleve.getNom());
		profile.setPrenom(eleve.getPrenom());
		profile.setDateNaissance(eleve.getDateNaissance());

		profile.setPresences(eleve.getPresenceList().stream()
				.map(presenceMapper::toPresenceAi)
				.toList());

		profile.setParticipations(eleve.getParticipationList().stream()
				.map(participationMapper::toParticipationAi)
				.toList());

		profile.setProgressions(eleve.getProgressionList().stream()
				.map(progressionMapper::toProgressAi)
				.toList());

		return profile;
	}
}
