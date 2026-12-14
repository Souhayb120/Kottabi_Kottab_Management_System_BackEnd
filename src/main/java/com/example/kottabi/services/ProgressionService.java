package com.example.kottabi.services;


import com.example.kottabi.DTO.ProgressionDTO.ProgressionRequestDTO;
import com.example.kottabi.DTO.ProgressionDTO.ProgressionResponseDTO;
import com.example.kottabi.models.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

@Service
public interface ProgressionService {
    Page<ProgressionResponseDTO> getRecentProgressions(int page , int size);
    ProgressionResponseDTO ajouterProgression(ProgressionRequestDTO progressionRequestDTO, UserEntity currentUser);
    Page<ProgressionResponseDTO> consulterProgressions(int page , int size);
    void supprimerProgression(long id);
    ProgressionResponseDTO modifierProgressionById(long id, ProgressionRequestDTO progressionRequestDTO, UserEntity currentUser);
    Page<ProgressionResponseDTO> consulterProgressionByEleveUserName(String username,int page , int size);
    Page<ProgressionResponseDTO> consulterProgressionByEnseignantUserName(String username,int page , int size);

}
