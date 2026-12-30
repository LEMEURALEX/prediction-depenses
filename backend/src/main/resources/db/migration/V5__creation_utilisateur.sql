CREATE TABLE utilisateur (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    -- Empreinte BCrypt, jamais le mot de passe
    mot_de_passe VARCHAR(255) NOT NULL,
    CONSTRAINT unique_utilisateur_email UNIQUE (email),
    -- Sans cette contrainte, deux casses d'un même email passeraient l'unicité
    CONSTRAINT check_utilisateur_email_minuscules CHECK (email = lower(email))
);
