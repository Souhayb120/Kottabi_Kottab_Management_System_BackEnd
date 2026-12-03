-- One presence per élève per day, and one result per élève per concours.
-- The services check this first and answer 409; these constraints stop races and direct inserts.
-- If this migration fails on an existing database, find the duplicates with:
--   SELECT eleve_id, date, COUNT(*) FROM presence GROUP BY eleve_id, date HAVING COUNT(*) > 1;
--   SELECT eleve_id, concour_id, COUNT(*) FROM participation GROUP BY eleve_id, concour_id HAVING COUNT(*) > 1;

ALTER TABLE presence
    ADD CONSTRAINT uk_presence_eleve_date UNIQUE (eleve_id, date);

ALTER TABLE participation
    ADD CONSTRAINT uk_participation_eleve_concour UNIQUE (eleve_id, concour_id);
