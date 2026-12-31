import { fireEvent, screen } from '@testing-library/react'
import type { MouvementResponse } from '../mouvement/types'

export const COURSES: MouvementResponse = {
  id: 1,
  libelle: 'Courses',
  montant: 12.5,
  sens: 'DEPENSE',
  recurrence: 'PONCTUEL',
  categorie: 'BESOIN',
  dateMouvement: '2026-12-01',
  dateFin: null,
}

export const LOYER: MouvementResponse = {
  ...COURSES,
  id: 2,
  libelle: 'Loyer',
  montant: 800,
  recurrence: 'FIXE',
  dateMouvement: '2020-05-28',
  dateFin: '2027-03-01',
}

export function saisir(libelle: string, valeur: string) {
  fireEvent.change(screen.getByLabelText(libelle), { target: { value: valeur } })
}

/** jsdom ne permet pas de saisir une date en partie : état du champ tel que le navigateur le signale. */
export function saisirDateIncomplete(libelle: string) {
  saisir(libelle, '')
  Object.defineProperty(screen.getByLabelText(libelle), 'validity', { value: { badInput: true } })
}
