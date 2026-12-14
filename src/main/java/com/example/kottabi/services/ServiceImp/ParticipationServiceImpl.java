package com.example.kottabi.services.ServiceImp;

import com.example.kottabi.Exceptions.ResourceNotFoundException;
import com.example.kottabi.DTO.ParticipationDTO.ParticipationRequestDTO;
import com.example.kottabi.DTO.ParticipationDTO.ParticipationResponseDTO;
import com.example.kottabi.mapper.ParticipationMapper;
import com.example.kottabi.mapper.PresenceMapper;
import com.example.kottabi.models.Concour;
import com.example.kottabi.models.Eleve;
import com.example.kottabi.models.Enseignant;
import com.example.kottabi.models.Participation;
import com.example.kottabi.models.UserEntity;
import com.example.kottabi.repositories.ConcourRepo;
import com.example.kottabi.repositories.EleveRepo;
import com.example.kottabi.repositories.EnseignantRepo;
import com.example.kottabi.repositories.ParticipationRepo;
import com.example.kottabi.services.ParticipationService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ParticipationServiceImpl implements ParticipationService {

	static final String DUPLICATE_PARTICIPATION = "Cet élève a déjà un résultat dans ce concours";

	private final ParticipationRepo participationRepo;
	private final ParticipationMapper participationMapper;
	private final EleveRepo eleveRepo;
	private final EnseignantRepo enseignantRepo;
	private final ConcourRepo concourRepo;

	public ParticipationServiceImpl(
		ParticipationRepo participationRepo,
		ParticipationMapper participationMapper,
		PresenceMapper presenceMapper,
		EleveRepo eleveRepo,
		EnseignantRepo enseignantRepo,
		ConcourRepo concourRepo
	) {
		this.participationRepo = participationRepo;
		this.participationMapper = participationMapper;
		this.eleveRepo = eleveRepo;
		this.enseignantRepo = enseignantRepo;
		this.concourRepo = concourRepo;
	}

	@CacheEvict(cacheNames = {"participations", "concours"}, allEntries = true)
	@Override
	public ParticipationResponseDTO registerParticipation(ParticipationRequestDTO participationRequestDTO) {
		if (participationRepo.existsByEleveIdAndConcourId(participationRequestDTO.getEleveId(), participationRequestDTO.getConcourId())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, DUPLICATE_PARTICIPATION);
		}
		Participation participation = participationMapper.toEntity(participationRequestDTO);
		Eleve eleve = eleveRepo
			.findById(participationRequestDTO.getEleveId())
			.orElseThrow(() -> new ResourceNotFoundException("eleve not found !! "));

		Enseignant enseignant = enseignantRepo
			.findById(participationRequestDTO.getEnseignantId())
			.orElseThrow(() -> new ResourceNotFoundException("enseignant not found !! "));

		Concour concour = concourRepo
			.findById(participationRequestDTO.getConcourId())
			.orElseThrow(() -> new ResourceNotFoundException("concour not found !! "));
		participation.setEleve(eleve);
		participation.setEnseignant(enseignant);
		participation.setConcour(concour);

		Participation participationSaved = participationRepo.save(participation);
		ParticipationResponseDTO participationResponseDTO = participationMapper.toDTO(participationSaved);
		return participationResponseDTO;
	}

	@Cacheable(value = "participations", key = "'page:' + #page + '-' + #size")
	@Override
	public Page<ParticipationResponseDTO> findAll(int page, int size) {
		Pageable pageableParticipations = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
		Page<Participation> participations = participationRepo.findAll(pageableParticipations);
		return participations.map(participation -> participationMapper.toDTO(participation));
	}

	@Cacheable(value = "participations", key = "'eleve:' + #username + '-' + #page + '-' + #size")
	@Override
	public Page<ParticipationResponseDTO> findByEleveUsername(String username, int page, int size) {
		Pageable pageableParticipations = PageRequest.of(page, size);
		Page<Participation> participations = participationRepo.findByEleveUsername(username, pageableParticipations);
		return participations.map(participation -> participationMapper.toDTO(participation));
	}

	@CacheEvict(cacheNames = {"participations", "concours"}, allEntries = true)
	@Override
	public void supprimerParticipation(long id) {
		Participation participation = participationRepo
			.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("participation not found !! "));
		participationRepo.delete(participation);
	}

	@CacheEvict(cacheNames = {"participations", "concours"}, allEntries = true)
	@Override
	public ParticipationResponseDTO modifierParticipation(long id, ParticipationRequestDTO participationRequestDTO, UserEntity currentUser) {
		Participation participation = participationRepo
			.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("participation not found !! "));
		AccesEnseignant.verifierAuteur(currentUser, participation.getEnseignant());
		if (participationRepo.existsByEleveIdAndConcourIdAndIdNot(
			participationRequestDTO.getEleveId(), participationRequestDTO.getConcourId(), id)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, DUPLICATE_PARTICIPATION);
		}

		participation.setNote(participationRequestDTO.getNote());
		participation.setCommentaire(participationRequestDTO.getCommentaire());
		participation.setClassement(participationRequestDTO.getClassement());

		Eleve eleve = eleveRepo
			.findById(participationRequestDTO.getEleveId())
			.orElseThrow(() -> new ResourceNotFoundException("eleve not found !! "));
		Enseignant enseignant = enseignantRepo
			.findById(AccesEnseignant.enseignantId(currentUser, participationRequestDTO.getEnseignantId()))
			.orElseThrow(() -> new ResourceNotFoundException("enseignant not found !! "));
		Concour concour = concourRepo
			.findById(participationRequestDTO.getConcourId())
			.orElseThrow(() -> new ResourceNotFoundException("concour not found !! "));

		participation.setEleve(eleve);
		participation.setEnseignant(enseignant);
		participation.setConcour(concour);

		Participation participationSaved = participationRepo.save(participation);
		return participationMapper.toDTO(participationSaved);
	}

	@Override
	public Page<ParticipationResponseDTO> findParticipationByEnseignantUserName(String userName , int page , int size) {
		Pageable pageableParticipations = PageRequest.of(page, size);
		Page<Participation> participations = participationRepo.findParticipationByEnseignant_Username(userName, pageableParticipations);
		return participations.map(participation -> participationMapper.toDTO(participation));
	}
}
