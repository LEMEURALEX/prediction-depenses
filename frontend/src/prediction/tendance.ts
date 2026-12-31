import { formaterMontant } from '../commun/montant'
import type { MoyenneGlissante } from './types'

/** Compare la dernière moyenne à la précédente. L'API en renvoie toujours quatre. */
export function decrireTendance(moyennes: MoyenneGlissante[]): string {
  const [precedente, derniere] = moyennes.slice(-2)
  return `Ponctuels : ${formaterMontant(derniere.montant)} en moyenne, ${comparer(
    precedente.montant,
    derniere.montant,
  )}`
}

function comparer(precedent: number, dernier: number): string {
  if (dernier > precedent) return 'en hausse'
  if (dernier < precedent) return 'en baisse'
  return 'stable'
}
