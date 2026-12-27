-- V4: legătura dintre contul clientului (auth) și dosarul lui (persons), făcută de un MODERATOR
-- după verificarea identității (KYC). Fără date: persoanele existente nu au încă un cont legat.

-- Contul clientului (= "sub" din JWT). NULL = nelegat încă, o stare reală, nu o valoare lipsă.
-- 60 > limita din auth (20): coloana nu trebuie migrată dacă auth crește limita.
-- UNIQUE: un cont vede un singur dosar. În H2/PostgreSQL UNIQUE acceptă oricâte NULL;
-- pe SQL Server ar trebui un filtered unique index (WHERE username IS NOT NULL).
ALTER TABLE persons ADD COLUMN username VARCHAR(60) NULL;
ALTER TABLE persons ADD CONSTRAINT uq_persons_username UNIQUE (username);

-- Audit: cine a făcut legătura și când. Fără UNIQUE: un moderator leagă mulți clienți.
ALTER TABLE persons ADD COLUMN linked_by VARCHAR(60) NULL;
ALTER TABLE persons ADD COLUMN linked_at TIMESTAMP NULL;
