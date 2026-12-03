package com.example.kottabi.models;

import org.hibernate.annotations.Formula;
import com.example.kottabi.enums.NiveauHifz;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class Concour {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long id;

	private String nom;
	private String description;
	private LocalDate dateCreation;

	@Enumerated(value = EnumType.STRING)
	private NiveauHifz niveauHifz;

	/** Computed by the database in the same SELECT; read-only. */
	@Formula("(select count(*) from participation p where p.concour_id = id)")
	private long participantCount;

	@OneToMany(mappedBy = "concour")
	private List<Participation> participationList;
}
