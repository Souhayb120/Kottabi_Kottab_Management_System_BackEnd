package com.example.kottabi.DTO.PresenceDTO;

import com.example.kottabi.controller.PageLimits;
import com.example.kottabi.enums.Statut;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A day's roll call: one statut per élève, saved together. */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AppelRequestDTO {

	@NotNull(message = "Date is required")
	private LocalDate date;

	@NotEmpty(message = "Presences are required")
	@Size(max = PageLimits.MAX_SIZE, message = "Too many presences")
	private List<@Valid @NotNull Ligne> presences;

	@Getter
	@Setter
	@AllArgsConstructor
	@NoArgsConstructor
	public static class Ligne {

		@Min(value = 1, message = "Eleve ID is required")
		private long eleveId;

		@NotNull(message = "Statut is required")
		private Statut statut;
	}
}
