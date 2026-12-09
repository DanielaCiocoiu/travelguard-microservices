-- V3: legătura poliță -> persoană devine o cheie străină reală.
-- V1 și V2 rămân neatinse: Flyway le-a aplicat deja și le verifică checksum-ul.

-- V1 avea două coloane pentru același lucru; Hibernate folosește doar person_id.
ALTER TABLE policies DROP COLUMN id_person;

-- Orice poliță are un proprietar (Policy.createdBy e optional = false).
ALTER TABLE policies ALTER COLUMN person_id SET NOT NULL;

-- Fără ON DELETE CASCADE (implicit RESTRICT): o persoană cu polițe nu poate fi ștearsă.
-- H2 creează automat un index pe coloana FK.
ALTER TABLE policies ADD CONSTRAINT fk_policies_person
    FOREIGN KEY (person_id) REFERENCES persons (id);

-- Entitatea folosește LocalDateTime; în V1 coloanele erau DATE, iar ddl-auto=validate le-ar respinge.
ALTER TABLE policies ALTER COLUMN issue_date SET DATA TYPE TIMESTAMP;
ALTER TABLE policies ALTER COLUMN last_day_coverage_period SET DATA TYPE TIMESTAMP;
