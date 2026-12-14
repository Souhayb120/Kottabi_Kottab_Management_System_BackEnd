package com.example.kottabi.DTO.EleveDTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class EleveRequestDTO {

	@NotBlank(message = "Username is required")
	@Size(max = 255, message = "Username must contain at most 255 characters")
	private String username;

	@NotBlank(message = "Prenom is required")
	@Size(max = 255, message = "Prenom must contain at most 255 characters")
	private String prenom;

	@NotBlank(message = "Nom is required")
	@Size(max = 255, message = "Nom must contain at most 255 characters")
	private String nom;

	@NotBlank(message = "Email is required")
	@Email
	@Size(max = 255, message = "Email must contain at most 255 characters")
	private String email;

	@NotBlank(message = "Tel is required")
	@Size(max = 50, message = "Tel must contain at most 50 characters")
	private String tel;


	@Size(min = 6, message = "Password must contain at least 6 characters")
	private String password;

	@NotNull(message = "Date de naissance is required")
	private LocalDate dateNaissance;
}
