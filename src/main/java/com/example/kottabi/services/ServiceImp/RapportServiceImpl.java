package com.example.kottabi.services.ServiceImp;

import com.example.kottabi.DTO.AI_DTO.AiRapportRequestDTO;
import com.example.kottabi.Exceptions.ResourceNotFoundException;
import com.example.kottabi.mapper.ParticipationMapper;
import com.example.kottabi.mapper.PresenceMapper;
import com.example.kottabi.mapper.ProgressionMapper;
import com.example.kottabi.models.Eleve;
import com.example.kottabi.repositories.EleveRepo;
import com.example.kottabi.services.RapportService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

@Service
public class RapportServiceImpl implements RapportService {

	private final EleveRepo eleveRepo;
	private final PresenceMapper presenceMapper;
	private final ParticipationMapper participationMapper;
	private final ProgressionMapper progressionMapper;
	private final PdfRapportService pdfRapportService;
	private final ChatClient chatClient;
	private final String systemPrompt;
	private final String userPromptTemplate;

	public RapportServiceImpl(
		EleveRepo eleveRepo,
		PresenceMapper presenceMapper,
		ParticipationMapper participationMapper,
		ProgressionMapper progressionMapper,
		PdfRapportService pdfRapportService,
		ChatClient.Builder chatClientBuilder,
		@Value("classpath:prompts/rapport-system.txt") Resource systemPrompt,
		@Value("classpath:prompts/rapport-user.txt") Resource userPromptTemplate
	) {
		this.eleveRepo = eleveRepo;
		this.presenceMapper = presenceMapper;
		this.participationMapper = participationMapper;
		this.progressionMapper = progressionMapper;
		this.pdfRapportService = pdfRapportService;
		this.chatClient = chatClientBuilder.build();
		this.systemPrompt = read(systemPrompt);
		this.userPromptTemplate = read(userPromptTemplate);
	}

	private static String read(Resource resource) {
		try {
			return resource.getContentAsString(StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot read prompt " + resource.getDescription(), e);
		}
	}

	@Override
	@Transactional(readOnly = true)
	public AiRapportRequestDTO donneesEleve(String username) {
		return toDonnees(
			eleveRepo.findByUsername(username).orElseThrow(() -> new ResourceNotFoundException("Élève introuvable"))
		);
	}

	@Override
	@Transactional(readOnly = true)
	public AiRapportRequestDTO donneesEleve(long eleveId) {
		return toDonnees(
			eleveRepo.findById(eleveId).orElseThrow(() -> new ResourceNotFoundException("Élève introuvable"))
		);
	}

	private AiRapportRequestDTO toDonnees(Eleve eleve) {
		AiRapportRequestDTO donnees = new AiRapportRequestDTO();
		donnees.setNom(eleve.getNom());
		donnees.setPrenom(eleve.getPrenom());
		donnees.setDateNaissance(eleve.getDateNaissance());
		donnees.setPresences(eleve.getPresenceList().stream().map(presenceMapper::toPresenceAi).toList());
		donnees.setParticipations(eleve.getParticipationList().stream().map(participationMapper::toParticipationAi).toList());
		donnees.setProgressions(eleve.getProgressionList().stream().map(progressionMapper::toProgressAi).toList());
		return donnees;
	}

	@Override
	public void genererRapport(long eleveId) {
		AiRapportRequestDTO eleve = donneesEleve(eleveId);

		// Placeholders, in order: prénom, nom, date de naissance, présences, progressions, participations.
		String userPrompt = userPromptTemplate.formatted(
			eleve.getPrenom(),
			eleve.getNom(),
			eleve.getDateNaissance(),
			eleve.getPresences(),
			eleve.getProgressions(),
			eleve.getParticipations()
		);

		String rapport = chatClient.prompt().system(systemPrompt).user(userPrompt).call().content();

		pdfRapportService.generatePdf(rapport, eleveId);
	}
}
