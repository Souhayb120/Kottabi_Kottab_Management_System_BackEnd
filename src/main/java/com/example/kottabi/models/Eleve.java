package com.example.kottabi.models;

import com.example.kottabi.enums.Role;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@AllArgsConstructor
public class Eleve extends UserEntity {



	private LocalDate dateNaissance;

	public Eleve() {
		super();
		setRole(Role.ELEVE);

	}

	// Newest first, like the paged /eleve/{username} endpoints: the frontend shows the first progression as the latest.
	@OneToMany(mappedBy = "eleve")
	@OrderBy("date DESC")
	private List<Presence> presenceList;

	@OneToMany(mappedBy = "eleve")
	@OrderBy("id DESC")
	private List<Progression> progressionList;

	@OneToMany(mappedBy = "eleve")
	private List<Participation> participationList;
}
