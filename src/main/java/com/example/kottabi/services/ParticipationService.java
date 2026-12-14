package com.example.kottabi.services;

import com.example.kottabi.DTO.ParticipationDTO.ParticipationRequestDTO;
import com.example.kottabi.DTO.ParticipationDTO.ParticipationResponseDTO;
import com.example.kottabi.models.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

@Service
public interface ParticipationService {
    ParticipationResponseDTO registerParticipation(ParticipationRequestDTO participationRequestDTO);
    Page<ParticipationResponseDTO> findAll(int page , int size);
    Page<ParticipationResponseDTO> findByEleveUsername(String username , int page , int size);
    void supprimerParticipation(long id);
    ParticipationResponseDTO modifierParticipation(long id, ParticipationRequestDTO participationRequestDTO, UserEntity currentUser);
    Page<ParticipationResponseDTO> findParticipationByEnseignantUserName(String userName, int page ,int size);
}
