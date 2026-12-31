import { useCallback, useEffect, useRef, useState } from 'react'

/**
 * Une seule écriture à la fois, annulée quand le composant disparaît.
 * Après un succès, l'opération reste en cours jusqu'au changement de page : un clic tardif
 * n'envoie pas une seconde requête.
 */
export function useOperation() {
  const [enCours, setEnCours] = useState(false)
  const controleur = useRef<AbortController | null>(null)

  useEffect(() => () => controleur.current?.abort(), [])

  const executer = useCallback(
    async <T>(
      appel: (signal: AbortSignal) => Promise<T>,
      reussir: (resultat: T) => void,
      echouer: (erreur: unknown) => void,
    ) => {
      if (controleur.current !== null) return
      const nouveau = new AbortController()
      controleur.current = nouveau
      setEnCours(true)

      let resultat: T
      try {
        resultat = await appel(nouveau.signal)
      } catch (erreur) {
        if (nouveau.signal.aborted) return
        controleur.current = null
        setEnCours(false)
        echouer(erreur)
        return
      }
      if (!nouveau.signal.aborted) reussir(resultat)
    },
    [],
  )

  return { enCours, executer }
}

export type Operation = ReturnType<typeof useOperation>
