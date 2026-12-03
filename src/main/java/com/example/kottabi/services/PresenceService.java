package com.example.kottabi.services;

import com.example.kottabi.enums.Statut;
import java.util.Map;
import com.example.kottabi.DTO.PresenceDTO.PresenceRequestDTO;
import com.example.kottabi.DTO.PresenceDTO.PresenceResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;


@Service
public interface PresenceService {
    PresenceResponseDTO enregistrerAbsenceEleve(PresenceRequestDTO presenceRequestDTO);
    void modifierAbsenceStatut(long id , String statut);
    void supprimerAbsence(long id);
    Page<PresenceResponseDTO> consulterLesAbsences(int page , int size);
    Page<PresenceResponseDTO> consulterPresencesByEleve(String username , int page , int size);


    Page<PresenceResponseDTO> getCurrentDayPresence(int page , int size);
    Page<PresenceResponseDTO> getPresenceByStatut(String statut , int page ,int size);

    /** Count per statut, every statut present (0 when none). */
    Map<Statut, Long> compterParStatut();
}
