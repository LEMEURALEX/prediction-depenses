ALTER TABLE mouvement ADD COLUMN date_fin DATE NULL;

ALTER TABLE mouvement ADD CONSTRAINT check_date_fin_fixe CHECK (
    date_fin IS NULL OR recurrence = 'FIXE'
);

-- Date de fin absente : la comparaison vaut NULL, ce qu'un CHECK accepte
ALTER TABLE mouvement ADD CONSTRAINT check_date_fin_non_anterieure CHECK (
    date_fin >= date_mouvement
);
