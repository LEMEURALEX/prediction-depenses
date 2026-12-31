import type { Categorie, Recurrence, Sens } from './types'

export const LIBELLES_SENS: Record<Sens, string> = {
  DEPENSE: 'Dépense',
  ENTREE: 'Entrée',
}

export const LIBELLES_RECURRENCE: Record<Recurrence, string> = {
  PONCTUEL: 'Ponctuel',
  FIXE: 'Fixe, chaque mois',
}

export const LIBELLES_CATEGORIE: Record<Categorie, string> = {
  BESOIN: 'Besoin',
  ENVIE: 'Envie',
  EPARGNE: 'Épargne',
}
