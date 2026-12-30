ALTER TABLE mouvement ADD CONSTRAINT check_categorie CHECK (
    (sens = 'ENTREE' AND categorie IS NULL) 
    OR
    (sens = 'DEPENSE' AND categorie IS NOT NULL)
);