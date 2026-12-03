package com.example.kottabi.DTO.UserDTO;

import com.example.kottabi.enums.Role;
import com.example.kottabi.models.UserEntity;

/** Public view of an account: never includes the password hash. */
public record UserResponseDTO(long id, String username, String nom, String prenom, String email, String tel, Role role) {

	public static UserResponseDTO from(UserEntity user) {
		return new UserResponseDTO(
			user.getId(), user.getUsername(), user.getNom(), user.getPrenom(), user.getEmail(), user.getTel(), user.getRole()
		);
	}
}
