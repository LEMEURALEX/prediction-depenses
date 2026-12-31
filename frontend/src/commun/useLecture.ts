import { useCallback, useEffect, useState } from 'react'
import { get } from './api'

export type EtatLecture<T> =
  | { type: 'chargement' }
  | { type: 'succes'; donnees: T }
  | { type: 'erreur'; erreur: unknown }

/**
 * Lit une ressource à l'affichage du composant ; l'appel est annulé quand il disparaît.
 * Si le chemin peut changer, donner une `key` au composant pour repartir du chargement.
 */
export function useLecture<T>(chemin: string) {
  const [etat, setEtat] = useState<EtatLecture<T>>({ type: 'chargement' })
  const [essai, setEssai] = useState(0)

  useEffect(() => {
    const controleur = new AbortController()
    const { signal } = controleur
    get<T>(chemin, { signal }).then(
      (donnees) => {
        if (!signal.aborted) setEtat({ type: 'succes', donnees })
      },
      (erreur: unknown) => {
        if (!signal.aborted) setEtat({ type: 'erreur', erreur })
      },
    )
    return () => controleur.abort()
  }, [chemin, essai])

  const reessayer = useCallback(() => {
    setEtat({ type: 'chargement' })
    setEssai((precedent) => precedent + 1)
  }, [])

  return { etat, reessayer }
}
