package com.example.kottabi.services;

import com.example.kottabi.DTO.UserDTO.ChangePasswordRequest;

public interface UserPasswordService {
	void changerLeMotDePasse(String username, ChangePasswordRequest passwordRequest);

	/** Emails a new generated password, to be changed at the next login. The old one keeps working if the email fails. */
	void reinitialiserMotDePasse(long id);
}
