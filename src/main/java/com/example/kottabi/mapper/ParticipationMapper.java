package com.example.kottabi.mapper;

import com.example.kottabi.DTO.AI_DTO.ParticipationAI;
import com.example.kottabi.DTO.ParticipationDTO.ParticipationBriefDTO;
import com.example.kottabi.DTO.ParticipationDTO.ParticipationRequestDTO;
import com.example.kottabi.DTO.ParticipationDTO.ParticipationResponseDTO;
import com.example.kottabi.models.Participation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ParticipationMapper {
	Participation toEntity(ParticipationRequestDTO participationRequestDTO);
	ParticipationResponseDTO toDTO(Participation participation);
	@Mapping(target = "concourTitle", source = "concour.nom")
	ParticipationAI toParticipationAi(Participation participation);
	ParticipationBriefDTO toBrief(Participation participation);
}
