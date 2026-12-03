package com.example.kottabi.DTO.ParticipationDTO;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ParticipationRequestDTO {

	@NotNull(message = "Note is required")
	@DecimalMin(value = "0", message = "Note must be at least 0")
	@DecimalMax(value = "20", message = "Note must be at most 20")  // notes are out of 20
	private Double note;

	@Size(max = 1000, message = "Commentaire must contain at most 1000 characters")
	private String commentaire;

	@Min(value = 1, message = "Classement must be at least 1")
	private int classement;

	@NotNull(message = "concourId is required")
	@Min(1)
	private long concourId;

	@NotNull(message = "eleveId is required")
	@Min(1)
	private long eleveId;

	@NotNull(message = "enseignantId is required")
	@Min(1)
	private long enseignantId;
}
