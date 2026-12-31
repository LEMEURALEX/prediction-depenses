import { ErreurApi } from '../commun/api'

export const MESSAGE_GENERAL = 'Une erreur est survenue. Veuillez réessayer plus tard.'

export interface ErreursFormulaire {
  parChamp: Record<string, string[]>
  general: string | null
}

export const AUCUNE_ERREUR: ErreursFormulaire = { parChamp: {}, general: null }

/** Répartit une erreur entre les champs affichés et le message général. */
export function repartirErreurs(erreur: unknown, champs: readonly string[]): ErreursFormulaire {
  const parChamp: Record<string, string[]> = {}
  let toutesPlacees = true

  const erreurs = erreur instanceof ErreurApi && erreur.statut === 400 ? erreur.erreurs : []
  for (const { champ, message } of erreurs) {
    if (champ !== null && message !== null && champs.includes(champ)) {
      parChamp[champ] = [...(parChamp[champ] ?? []), message]
    } else {
      toutesPlacees = false
    }
  }
  return { parChamp, general: erreurs.length > 0 && toutesPlacees ? null : MESSAGE_GENERAL }
}
