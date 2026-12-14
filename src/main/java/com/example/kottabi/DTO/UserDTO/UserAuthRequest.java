package com.example.kottabi.DTO.UserDTO;

import com.example.kottabi.enums.Role;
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
public class UserAuthRequest {

	@NotBlank(message = "Username is required")
	@Size(max = 255, message = "Username must contain at most 255 characters")
	private String username;

	@NotBlank(message = "Nom is required")
	@Size(max = 255, message = "Nom must contain at most 255 characters")
	private String nom;

	@NotBlank(message = "Prenom is required")
	@Size(max = 255, message = "Prenom must contain at most 255 characters")
	private String prenom;

	@NotBlank(message = "Email is required")
	@Email
	@Size(max = 255, message = "Email must contain at most 255 characters")
	private String email;

	private LocalDate dateNaissance;

	@NotBlank(message = "Tel is required")
	@Size(max = 50, message = "Tel must contain at most 50 characters")
	private String tel;

	@NotBlank(message = "Password is required")
	@Size(min = 8, message = "Password must contain at least 6 characters")
	private String password;

	@NotNull(message = "Role is required")
	private Role role;

	@Size(max = 255, message = "Specialite must contain at most 255 characters")
	private String specialite;
	@Size(max = 1000, message = "Description must contain at most 1000 characters")
	private String description;
}
