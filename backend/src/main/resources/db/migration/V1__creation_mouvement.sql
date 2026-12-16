CREATE TABLE mouvement (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    libelle VARCHAR(255) NOT NULL,
    salaire NUMERIC(12,2) NOT NULL CHECK (salaire > 0),
    sens VARCHAR(10) NOT NULL CHECK (sens IN ('ENTREE','DEPENSE')),
    recurrence VARCHAR(10) NOT NULL CHECK (recurrence IN ('FIXE','PONCTUEL')),
    categorie VARCHAR(10) CHECK (categorie IN ('BESOIN','ENVIE','EPARGNE')),
    date DATE NOT NULL
);