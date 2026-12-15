package com.example.kottabi.DTO.UserDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ResetPasswordRequest {

	/** Username or email, as given to forgotPassword. */
	@NotBlank(message = "Username or email is required")
	@Size(max = 255)
	private String identifier;

	@NotBlank(message = "Code is required")
	@Pattern(regexp = "\\d{6}", message = "The code has 6 digits")
	private String code;

	@NotBlank(message = "New password is required")
	@Size(min = 8, message = "Password must contain at least 8 characters")
	private String newPassword;
}
