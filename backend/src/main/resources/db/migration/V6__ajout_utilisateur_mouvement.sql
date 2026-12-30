-- Données d'essai, sans propriétaire connu
DELETE FROM mouvement;

ALTER TABLE mouvement ADD COLUMN utilisateur_id BIGINT NOT NULL;

ALTER TABLE mouvement ADD CONSTRAINT fk_mouvement_utilisateur
    FOREIGN KEY (utilisateur_id) REFERENCES utilisateur (id) ON DELETE CASCADE;

-- PostgreSQL n'indexe pas les clés étrangères
CREATE INDEX index_mouvement_utilisateur_id ON mouvement (utilisateur_id);
