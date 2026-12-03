package com.example.kottabi.services.ServiceImp;

import com.example.kottabi.DTO.StatistiqueDTO.StatistiquesDTO;
import com.example.kottabi.repositories.ConcourRepo;
import com.example.kottabi.repositories.EleveRepo;
import com.example.kottabi.repositories.EnseignantRepo;
import com.example.kottabi.repositories.ParticipationRepo;
import com.example.kottabi.repositories.ProgressionRepo;
import com.example.kottabi.services.PresenceService;
import com.example.kottabi.services.StatistiqueService;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StatistiqueServiceImpl implements StatistiqueService {

	private final EleveRepo eleveRepo;
	private final EnseignantRepo enseignantRepo;
	private final ConcourRepo concourRepo;
	private final ProgressionRepo progressionRepo;
	private final ParticipationRepo participationRepo;
	private final PresenceService presenceService;

	public StatistiqueServiceImpl(
		EleveRepo eleveRepo,
		EnseignantRepo enseignantRepo,
		ConcourRepo concourRepo,
		ProgressionRepo progressionRepo,
		ParticipationRepo participationRepo,
		PresenceService presenceService
	) {
		this.eleveRepo = eleveRepo;
		this.enseignantRepo = enseignantRepo;
		this.concourRepo = concourRepo;
		this.progressionRepo = progressionRepo;
		this.participationRepo = participationRepo;
		this.presenceService = presenceService;
	}

	/** Not evicted by writes: expires after RedisCacheConfig.STATS_TTL (1 min). */
	@Cacheable(value = "stats", key = "'all'")
	@Override
	@Transactional(readOnly = true)
	public StatistiquesDTO consulterStatistiques() {
		return new StatistiquesDTO(
			eleveRepo.count(),
			enseignantRepo.count(),
			concourRepo.count(),
			progressionRepo.count(),
			participationRepo.count(),
			presenceService.compterParStatut()
		);
	}
}
