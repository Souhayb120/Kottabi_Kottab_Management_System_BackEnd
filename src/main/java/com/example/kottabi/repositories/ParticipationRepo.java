package com.example.kottabi.repositories;

import com.example.kottabi.models.Participation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

// List queries load the concours, élève and enseignant in the same SELECT (no extra queries per row).
public interface ParticipationRepo extends JpaRepository<Participation, Long> {

    @EntityGraph(attributePaths = {"concour", "eleve", "enseignant"})
    Page<Participation> findAll(Pageable pageable);

    boolean existsByEleveIdAndConcourId(long eleveId, long concourId);

    boolean existsByEleveIdAndConcourIdAndIdNot(long eleveId, long concourId, long id);

    @EntityGraph(attributePaths = {"concour", "eleve", "enseignant"})
    Page<Participation> findByEleveUsername(String eleveUsername, Pageable pageable);

    @EntityGraph(attributePaths = {"concour", "eleve", "enseignant"})
    Page<Participation> findParticipationByEnseignant_Username(String enseignantUsername, Pageable pageable);
}
