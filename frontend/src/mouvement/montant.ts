import type { Sens } from './types'

const formatMontant = new Intl.NumberFormat('fr-FR', { style: 'currency', currency: 'EUR' })

/** Montant précédé de son signe : + pour une entrée, − pour une dépense. */
export function formaterMontant(montant: number, sens: Sens): string {
  return `${sens === 'ENTREE' ? '+' : '−'}${formatMontant.format(montant)}`
}
