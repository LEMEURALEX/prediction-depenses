import type { Sens } from './types'

const LISTE = '/mouvements'

/** État de navigation des liens vers la création. */
export interface EtatCreation {
  /** Page à afficher après la création ou l'annulation, sans le mois. */
  retour: string
}

export function cheminListe(mois: string): string {
  return ajouterMois(LISTE, mois)
}

/** `mois` : mois affiché dans la page d'origine, pour y revenir. */
export function cheminCreation(mois: string, sens?: Sens): string {
  const chemin = ajouterMois('/mouvements/nouveau', mois)
  return sens === undefined ? chemin : `${chemin}&sens=${sens}`
}

export function cheminModification(id: number | null, mois: string): string {
  return ajouterMois(`/mouvements/${id}/modifier`, mois)
}

/** Retour à la page d'origine, ou à la liste si elle est inconnue (nouvel onglet, adresse saisie). */
export function cheminRetour(etat: unknown, mois: string): string {
  return ajouterMois(estEtatCreation(etat) ? etat.retour : LISTE, mois)
}

function ajouterMois(chemin: string, mois: string): string {
  return `${chemin}?mois=${mois}`
}

function estEtatCreation(etat: unknown): etat is EtatCreation {
  return (
    typeof etat === 'object' && etat !== null && 'retour' in etat && typeof etat.retour === 'string'
  )
}
