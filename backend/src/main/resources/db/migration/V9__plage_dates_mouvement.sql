-- Mêmes limites que MoisValideValidator : un mois hors plage ne peut pas être consulté

-- Dates existantes ramenées à la limite la plus proche. Un seul UPDATE : modifier une date avant
-- l'autre pourrait violer check_date_fin_non_anterieure
UPDATE mouvement
SET date_mouvement = LEAST(GREATEST(date_mouvement, DATE '2000-01-01'), DATE '2100-12-31'),
    -- LEAST et GREATEST ignorent NULL : une date de fin absente doit le rester
    date_fin = CASE
        WHEN date_fin IS NOT NULL THEN LEAST(GREATEST(date_fin, DATE '2000-01-01'), DATE '2100-12-31')
    END
WHERE date_mouvement NOT BETWEEN DATE '2000-01-01' AND DATE '2100-12-31'
   OR date_fin NOT BETWEEN DATE '2000-01-01' AND DATE '2100-12-31';

ALTER TABLE mouvement ADD CONSTRAINT check_date_mouvement_plage CHECK (
    date_mouvement BETWEEN DATE '2000-01-01' AND DATE '2100-12-31'
);

-- Date de fin absente : la comparaison vaut NULL, ce qu'un CHECK accepte
ALTER TABLE mouvement ADD CONSTRAINT check_date_fin_plage CHECK (
    date_fin BETWEEN DATE '2000-01-01' AND DATE '2100-12-31'
);
