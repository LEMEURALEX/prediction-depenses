-- Faux : compte bloqué, jusqu'à ce qu'un administrateur remette la valeur à vrai en base
ALTER TABLE utilisateur ADD COLUMN autorise BOOLEAN NOT NULL DEFAULT TRUE;

-- Échecs de mot de passe consécutifs, remis à 0 par un succès ou par le blocage (5e échec)
ALTER TABLE utilisateur ADD COLUMN essais_rates INTEGER NOT NULL DEFAULT 0;

ALTER TABLE utilisateur ADD CONSTRAINT check_utilisateur_essais_rates CHECK (essais_rates BETWEEN 0 AND 4);
