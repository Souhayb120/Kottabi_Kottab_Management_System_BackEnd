package com.example.kottabi.services;

import com.example.kottabi.enums.Statut;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import com.example.kottabi.DTO.PresenceDTO.AppelRequestDTO;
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

    /** Every presence recorded on that day. */
    List<PresenceResponseDTO> consulterAppel(LocalDate date);

    /** Creates or updates each élève's presence for the day, all or nothing. Returns the day's presences. */
    List<PresenceResponseDTO> faireAppel(AppelRequestDTO appel);

    /** Count per statut, every statut present (0 when none). */
    Map<Statut, Long> compterParStatut();
}
