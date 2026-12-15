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
public class VerifyResetCodeRequest {

	@NotBlank(message = "Username or email is required")
	@Size(max = 255)
	private String identifier;

	@NotBlank(message = "Code is required")
	@Pattern(regexp = "\\d{6}", message = "The code has 6 digits")
	private String code;
}
