package com.example.kottabi.DTO.StatistiqueDTO;

import com.example.kottabi.enums.Statut;

import java.io.Serializable;
import java.util.Map;

/** Everything the dashboard shows, in one response. Serializable: it is cached in Redis ("stats"). */
public record StatistiquesDTO(
	long eleves,
	long enseignants,
	long concours,
	long progressions,
	long participations,
	Map<Statut, Long> presences
) implements Serializable {}
