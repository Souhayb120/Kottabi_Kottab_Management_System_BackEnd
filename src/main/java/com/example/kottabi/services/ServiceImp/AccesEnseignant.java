package com.example.kottabi.services.ServiceImp;

import com.example.kottabi.models.Enseignant;
import com.example.kottabi.models.UserEntity;
import org.springframework.security.access.AccessDeniedException;

/** An enseignant records and edits only in their own name; an admin chooses the enseignant. */
final class AccesEnseignant {

	private AccesEnseignant() {}

	/** The logged-in enseignant's id, whatever the body says; for an admin, the id from the body. */
	static long enseignantId(UserEntity currentUser, long demande) {
		return currentUser instanceof Enseignant moi ? moi.getId() : demande;
	}

	static void verifierAuteur(UserEntity currentUser, Enseignant auteur) {
		if (currentUser instanceof Enseignant moi && (auteur == null || auteur.getId() != moi.getId())) {
			throw new AccessDeniedException("Vous ne pouvez modifier que vos propres saisies.");
		}
	}
}
