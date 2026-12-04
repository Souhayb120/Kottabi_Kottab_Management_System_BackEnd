package com.example.kottabi.DTO.UserDTO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private String token;
    /** True until the user replaces the generated password: the frontend sends them to /change-password. */
    private boolean mustChangePassword;
}