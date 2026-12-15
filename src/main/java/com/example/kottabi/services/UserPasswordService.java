package com.example.kottabi.services;

import com.example.kottabi.DTO.UserDTO.ChangePasswordRequest;
import com.example.kottabi.DTO.UserDTO.ResetPasswordRequest;

public interface UserPasswordService {
	void changerLeMotDePasse(String username, ChangePasswordRequest passwordRequest);

	/** Emails a new generated password, to be changed at the next login. The old one keeps working if the email fails. */
	void reinitialiserMotDePasse(long id);

	/** Emails a 6-digit code to the account's address. 404 for an unknown account, 400 for an account without email. */
	void envoyerCodeOubli(String identifier);

	/** Checks the code without using it up (a wrong one counts as a try). 400 when wrong or expired. */
	void verifierCode(String identifier, String code);

	/** Sets the new password when the code is right. Returns the username, to log in. */
	String reinitialiserAvecCode(ResetPasswordRequest request);
}
