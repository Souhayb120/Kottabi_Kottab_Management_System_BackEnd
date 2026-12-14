-- Deleting an enseignant used to delete (ON DELETE CASCADE) every progression and participation they recorded.
-- The élève's history now stays, without an enseignant.

ALTER TABLE progression DROP FOREIGN KEY fk_progression_enseignant;

ALTER TABLE progression
    ADD CONSTRAINT fk_progression_enseignant
        FOREIGN KEY (enseignant_id)
            REFERENCES user_entity (id)
            ON DELETE SET NULL;

ALTER TABLE participation DROP FOREIGN KEY fk_participation_enseignant;

ALTER TABLE participation
    ADD CONSTRAINT fk_participation_enseignant
        FOREIGN KEY (enseignant_id)
            REFERENCES user_entity (id)
            ON DELETE SET NULL;
