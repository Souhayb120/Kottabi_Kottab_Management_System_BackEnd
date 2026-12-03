package com.example.kottabi.services;

import com.example.kottabi.DTO.AI_DTO.AiRapportRequestDTO;

public interface RapportService {

	/** A student's profile with attendance, progress and participations (also used by GET /api/eleve/me). */
	AiRapportRequestDTO donneesEleve(String username);

	AiRapportRequestDTO donneesEleve(long eleveId);

	/** Asks the AI model for a written report on the student and saves it as a PDF. */
	void genererRapport(long eleveId);
}
