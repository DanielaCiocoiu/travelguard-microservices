-- PostgreSQL nu creeaza index pe coloana unui foreign key (H2 o face).
-- Fara el, politele unui client si verificarea FK la stergerea unei persoane ar citi tot tabelul policies.
CREATE INDEX idx_policies_person_id ON policies (person_id);
