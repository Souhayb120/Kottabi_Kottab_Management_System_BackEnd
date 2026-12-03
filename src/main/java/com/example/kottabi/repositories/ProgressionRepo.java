package com.example.kottabi.repositories;

import com.example.kottabi.models.Progression;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

// List queries load the élève and enseignant in the same SELECT (no extra queries per row).
public interface ProgressionRepo extends JpaRepository<Progression, Long> {

	@EntityGraph(attributePaths = {"eleve", "enseignant"})
	Page<Progression> findAll(Pageable pageable);

	@EntityGraph(attributePaths = {"eleve", "enseignant"})
	Page<Progression> findByEleveUsername(String username, Pageable pageable);

	@EntityGraph(attributePaths = {"eleve", "enseignant"})
	Page<Progression> findTop6ByOrderByIdDesc(Pageable pageable);

	@EntityGraph(attributePaths = {"eleve", "enseignant"})
	Page<Progression> findProgressionsByEnseignant_Username(String enseignantUsername, Pageable pageable);
}
