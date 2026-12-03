package com.example.kottabi.DTO.ProgressionDTO;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ProgressionRequestDTO {

	/** Longest surah: Al-Baqara, 286 verses. */
	public static final int MAX_VERSET = 286;

	@NotBlank(message = "Sourat is required")
	@Size(max = 255, message = "Sourat must contain at most 255 characters")
	private String sourat;

	@Min(value = 1, message = "versetDebut must be at least 1")
	@Max(value = MAX_VERSET, message = "versetDebut must be at most " + MAX_VERSET)
	private int versetDebut;

	@Min(value = 1, message = "versetFin must be at least 1")
	@Max(value = MAX_VERSET, message = "versetFin must be at most " + MAX_VERSET)
	private int versetFin;

	@Min(value = 1, message = "eleveId is required")
	private long eleveId;

	@Min(value = 1, message = "enseignantId is required")
	private long enseignantId;

	/** Reported as the field "versetFinApresDebut". */
	@AssertTrue(message = "versetFin must be greater than or equal to versetDebut")
	public boolean isVersetFinApresDebut() {
		return versetFin >= versetDebut;
	}
}
