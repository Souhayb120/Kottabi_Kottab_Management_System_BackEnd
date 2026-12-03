package com.example.kottabi.mapper;

import com.example.kottabi.DTO.ConcourDTO.ConcourRequestDTO;
import com.example.kottabi.DTO.ConcourDTO.ConcourResponseDTO;
import com.example.kottabi.models.Concour;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ConcourMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "participantCount", ignore = true)
    @Mapping(target = "participationList", ignore = true)
    Concour toEntity(ConcourRequestDTO concourRequestDTO);
    @Mapping(target = "id", source = "id")
    ConcourResponseDTO toDTO(Concour concour);
}
