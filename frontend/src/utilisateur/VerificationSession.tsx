import type { ReactNode } from 'react'
import { useSession } from './contexteSession'
import { MESSAGE_GENERAL } from '../commun/erreursFormulaire'

/** N'affiche aucune page tant que l'état de la session est inconnu. */
function VerificationSession({ children }: { children: ReactNode }) {
  const { etat, reessayer } = useSession()

  if (etat.type === 'verification') {
    return (
      <main className="page">
        <p role="status">Chargement…</p>
      </main>
    )
  }
  if (etat.type === 'injoignable') {
    return (
      <main className="page">
        <h1>Prédiction des dépenses</h1>
        <p className="alerte" role="alert">
          {MESSAGE_GENERAL}
        </p>
        <button className="bouton" type="button" onClick={() => void reessayer()}>
          Réessayer
        </button>
      </main>
    )
  }
  return children
}

export default VerificationSession
