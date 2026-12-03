package com.example.kottabi.DTO.ConcourDTO;

import com.example.kottabi.enums.NiveauHifz;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ConcourRequestDTO {

    @NotBlank(message = "Nom is required")
    @Size(max = 255, message = "Nom must contain at most 255 characters")
    private String nom;

    @Size(max = 1000, message = "Description must contain at most 1000 characters")
    private String description;

    @NotNull(message = "Date de creation is required")
    private LocalDate dateCreation;

    @NotNull(message = "Niveau hifz is required")
    private NiveauHifz niveauHifz;
}
