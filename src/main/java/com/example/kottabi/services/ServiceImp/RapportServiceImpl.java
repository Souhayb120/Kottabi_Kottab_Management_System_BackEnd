package com.example.kottabi.services.ServiceImp;

import com.example.kottabi.DTO.AI_DTO.AiRapportRequestDTO;
import com.example.kottabi.DTO.AI_DTO.PresenceAI;
import com.example.kottabi.Exceptions.ResourceNotFoundException;
import com.example.kottabi.enums.Statut;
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
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

	/**
	 * Attendance over the last month, counted here: the model does not know today's date and is unreliable at arithmetic.
	 * A late arrival counts as attended; an excused absence is still an absence.
	 */
	static String resumerPresences(List<PresenceAI> presences, LocalDate aujourdhui) {
		LocalDate debut = aujourdhui.minusMonths(1);
		Map<Statut, Long> parStatut = presences.stream()
			.filter(p -> p.getDate() != null && p.getStatut() != null)
			.filter(p -> p.getDate().isAfter(debut) && !p.getDate().isAfter(aujourdhui))
			.collect(Collectors.groupingBy(PresenceAI::getStatut, Collectors.counting()));
		long total = parStatut.values().stream().mapToLong(Long::longValue).sum();
		if (total == 0) {
			return "لا توجد بيانات حضور للشهر الأخير";
		}
		long presents = parStatut.getOrDefault(Statut.PRESENT, 0L);
		long retards = parStatut.getOrDefault(Statut.RETARD, 0L);
		return "الفترة: من " + debut.plusDays(1) + " إلى " + aujourdhui
			+ "\nعدد الأيام المسجلة: " + total
			+ "\nحاضر: " + presents
			+ "\nمتأخر: " + retards
			+ "\nغائب: " + parStatut.getOrDefault(Statut.ABSENT, 0L)
			+ "\nغائب بعذر: " + parStatut.getOrDefault(Statut.EXCUSE, 0L)
			+ "\nنسبة الحضور: " + Math.round(100.0 * (presents + retards) / total) + "%";
	}

	@Override
	public void genererRapport(long eleveId) {
		AiRapportRequestDTO eleve = donneesEleve(eleveId);

		// Placeholders, in order: prénom, nom, date de naissance, présences, progressions, participations.
		String userPrompt = userPromptTemplate.formatted(
			eleve.getPrenom(),
			eleve.getNom(),
			eleve.getDateNaissance(),
			resumerPresences(eleve.getPresences(), LocalDate.now()),
			eleve.getProgressions(),
			eleve.getParticipations()
		);

		String rapport = chatClient.prompt().system(systemPrompt).user(userPrompt).call().content();

		pdfRapportService.generatePdf(rapport, eleveId);
	}
}
