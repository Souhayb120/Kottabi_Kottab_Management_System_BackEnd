package com.example.kottabi.services;

import com.example.kottabi.DTO.UserDTO.ChangePasswordRequest;

public interface UserPasswordService {
	void changerLeMotDePasse(String username, ChangePasswordRequest passwordRequest);
}
