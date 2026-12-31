import { formaterMontant } from '../commun/montant'
import type { Repartition } from './types'

export interface DescriptionEcart {
  texte: string
  etat: 'neutre' | 'erreur' | 'succes'
}

/** Phrase d'écart : dépasser la cible est un problème, sauf pour l'épargne. */
export function decrireEcart(categorie: keyof Repartition, ecart: number): DescriptionEcart {
  const montant = formaterMontant(Math.abs(ecart))

  if (categorie === 'epargne') {
    if (ecart > 0) return { texte: `Encore ${montant} pour atteindre l'objectif`, etat: 'neutre' }
    if (ecart === 0) return { texte: 'Objectif atteint', etat: 'neutre' }
    return { texte: `${montant} de plus que l'objectif`, etat: 'succes' }
  }
  if (ecart > 0) return { texte: `Il reste ${montant}`, etat: 'neutre' }
  if (ecart === 0) return { texte: 'Budget atteint', etat: 'neutre' }
  return { texte: `Dépassé de ${montant}`, etat: 'erreur' }
}
