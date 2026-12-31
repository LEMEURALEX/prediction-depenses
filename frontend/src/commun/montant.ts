const formatMontant = new Intl.NumberFormat('fr-FR', { style: 'currency', currency: 'EUR' })

/** Exemples : « 12,50 € », « −12,50 € ». */
export function formaterMontant(montant: number): string {
  // Intl écrit un trait d'union à la place du signe moins
  return `${montant < 0 ? '−' : ''}${formatMontant.format(Math.abs(montant))}`
}
