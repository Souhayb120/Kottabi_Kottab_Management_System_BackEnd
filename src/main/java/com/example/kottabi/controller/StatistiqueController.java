package com.example.kottabi.controller;

import com.example.kottabi.DTO.StatistiqueDTO.StatistiquesDTO;
import com.example.kottabi.services.StatistiqueService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
public class StatistiqueController {

	private final StatistiqueService statistiqueService;

	public StatistiqueController(StatistiqueService statistiqueService) {
		this.statistiqueService = statistiqueService;
	}

	/** Dashboard counters in one request (replaces the separate count endpoints). */
	@GetMapping
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public StatistiquesDTO consulterStatistiques() {
		return statistiqueService.consulterStatistiques();
	}
}
