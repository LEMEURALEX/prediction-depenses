import type { BudgetMensuel, Repartition } from './types'

/** Espace entre deux segments empilés. */
export const ESPACE = 2
/** Hauteur d'un montant non nul trop petit pour être visible à l'échelle. */
export const HAUTEUR_MIN = 1

/** Ordre d'empilement, du bas vers le haut. */
const CATEGORIES = ['besoin', 'envie', 'epargne'] as const

/** `bas` et `haut` : distances à la ligne de base. */
export interface Segment {
  categorie: keyof Repartition
  bas: number
  haut: number
}

export interface Barre {
  mois: string
  /** Sans les montants nuls. */
  segments: Segment[]
  /** Distance du trait des revenus à la ligne de base. */
  revenus: number
}

/**
 * Barres empilées, à la même échelle pour tous les mois : le plus grand montant occupe `hauteur`.
 * De très petits segments peuvent dépasser de quelques unités, pour rester visibles et séparés.
 */
export function calculerBarres(historique: BudgetMensuel[], hauteur: number): Barre[] {
  const maximum = Math.max(0, ...historique.flatMap(({ revenus, reel }) => [revenus, totaliser(reel)]))
  const mettreAEchelle = (montant: number) => (maximum === 0 ? 0 : (montant / maximum) * hauteur)

  return historique.map(({ mois, revenus, reel }) => ({
    mois,
    segments: empiler(reel, mettreAEchelle),
    revenus: mettreAEchelle(revenus),
  }))
}

function empiler(reel: Repartition, mettreAEchelle: (montant: number) => number): Segment[] {
  const segments: Segment[] = []
  let cumul = 0
  for (const categorie of CATEGORIES) {
    if (reel[categorie] === 0) continue
    cumul += reel[categorie]
    const precedent = segments.at(-1)
    // L'espace est pris sur le segment du dessus : le haut de la barre reste à l'échelle
    const bas = precedent === undefined ? 0 : precedent.haut + ESPACE
    segments.push({ categorie, bas, haut: Math.max(mettreAEchelle(cumul), bas + HAUTEUR_MIN) })
  }
  return segments
}

function totaliser({ besoin, envie, epargne }: Repartition): number {
  return besoin + envie + epargne
}
