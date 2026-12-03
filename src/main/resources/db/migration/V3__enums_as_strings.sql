-- The entities store enums by name (@Enumerated(EnumType.STRING)), but V1 created these columns as INT,
-- so a database built by Flyway alone rejected every insert. Databases first created by Hibernate
-- (ddl-auto=update) have ENUM columns for role/niveau_hifz and an ordinal TINYINT for presence.statut.
-- These statements bring both kinds of database to the same VARCHAR columns.

ALTER TABLE user_entity MODIFY role VARCHAR(20);

ALTER TABLE concour MODIFY niveau_hifz VARCHAR(20);

-- presence.statut was stored as an ordinal: convert the values to names, in Statut enum order.
ALTER TABLE presence ADD COLUMN statut_name VARCHAR(20);

UPDATE presence
SET statut_name = CASE statut
    WHEN 0 THEN 'PRESENT'
    WHEN 1 THEN 'RETARD'
    WHEN 2 THEN 'ABSENT'
    WHEN 3 THEN 'EXCUSE'
END;

ALTER TABLE presence DROP COLUMN statut;

ALTER TABLE presence RENAME COLUMN statut_name TO statut;

CREATE INDEX idx_presence_statut ON presence (statut);
