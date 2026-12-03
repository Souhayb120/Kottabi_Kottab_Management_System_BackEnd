package com.example.kottabi.services;

import com.example.kottabi.DTO.EnseignantDTO.EnseignantRequestDTO;
import com.example.kottabi.DTO.EnseignantDTO.EnseignantResponseDTO;
import org.springframework.data.domain.Page;

public interface EnseignantService {

    EnseignantResponseDTO ajouterEnseignant(EnseignantRequestDTO enseignantRequestDTO);
    EnseignantResponseDTO editEnseignant(long id , EnseignantRequestDTO enseignantRequestDTO);
    void supprimerEnseignant(long id);
    EnseignantResponseDTO consulterEnseignantById(long id);
    EnseignantResponseDTO consulterEnseignantByUsername(String username);
    Page<EnseignantResponseDTO> consulterEnseignantBySpecialite(String specialite,int page , int size);
    Page<EnseignantResponseDTO> consulterEnseignants(int page , int size);
}
