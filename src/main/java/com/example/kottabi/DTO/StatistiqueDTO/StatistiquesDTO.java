package com.example.kottabi.DTO.StatistiqueDTO;

import com.example.kottabi.enums.Statut;

import java.util.Map;

/** Everything the dashboard shows, in one response. */
public record StatistiquesDTO(
	long eleves,
	long enseignants,
	long concours,
	long progressions,
	long participations,
	Map<Statut, Long> presences
) {}
