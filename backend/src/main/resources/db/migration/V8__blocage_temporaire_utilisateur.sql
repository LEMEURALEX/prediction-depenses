-- Les comptes déjà bloqués sont débloqués
ALTER TABLE utilisateur DROP COLUMN autorise;

-- Fin du blocage après cinq échecs de mot de passe ; vide ou passée : compte non bloqué
ALTER TABLE utilisateur ADD COLUMN bloque_jusqua TIMESTAMPTZ;
