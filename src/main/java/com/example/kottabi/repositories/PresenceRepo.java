package com.example.kottabi.repositories;

import com.example.kottabi.enums.Statut;
import com.example.kottabi.models.Presence;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Sort;

// List queries load the élève in the same SELECT (no extra query per row).
public interface PresenceRepo extends JpaRepository<Presence, Long> {

    @EntityGraph(attributePaths = "eleve")
    Page<Presence> findAll(Pageable pageable);

    boolean existsByEleveIdAndDate(long eleveId, LocalDate date);

    @EntityGraph(attributePaths = "eleve")
    Page<Presence> findByEleveUsername(String username, Pageable pageable);

    @EntityGraph(attributePaths = "eleve")
    Page<Presence> findByDate(LocalDate date, Pageable pageable);

    @EntityGraph(attributePaths = "eleve")
    List<Presence> findByDate(LocalDate date, Sort sort);

    @EntityGraph(attributePaths = "eleve")
    List<Presence> findByDateAndEleveIdIn(LocalDate date, Collection<Long> eleveIds);

    @EntityGraph(attributePaths = "eleve")
    Page<Presence> findByStatut(Statut statut, Pageable pageable);

    /** Rows of [Statut, Long]. */
    @Query("select p.statut, count(p) from Presence p group by p.statut")
    List<Object[]> countGroupByStatut();
}
