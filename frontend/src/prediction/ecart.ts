import type { DescriptionEcart } from '../budget/ecart'
import type { Repartition } from '../budget/types'
import { formaterMontant } from '../commun/montant'

/** Phrase d'écart d'un mois prévu : dépasser la cible est un problème, sauf pour l'épargne. */
export function decrireEcartPrevu(categorie: keyof Repartition, ecart: number): DescriptionEcart {
  const montant = formaterMontant(Math.abs(ecart))

  if (categorie === 'epargne') {
    if (ecart > 0) {
      return { texte: `Il manquerait ${montant} pour atteindre l'objectif`, etat: 'neutre' }
    }
    if (ecart === 0) return { texte: 'Objectif atteint', etat: 'neutre' }
    return { texte: `${montant} de plus que l'objectif`, etat: 'succes' }
  }
  if (ecart > 0) return { texte: `Il resterait ${montant}`, etat: 'neutre' }
  if (ecart === 0) return { texte: 'Budget atteint', etat: 'neutre' }
  return { texte: `Dépassement prévu de ${montant}`, etat: 'erreur' }
}
