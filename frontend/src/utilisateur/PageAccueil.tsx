import { useState } from 'react'
import { useSession } from './contexteSession'
import { MESSAGE_GENERAL } from '../commun/erreursFormulaire'

/** Page provisoire, en attendant l'écran des mouvements. */
function PageAccueil() {
  const { etat, deconnecter } = useSession()
  const [envoiEnCours, setEnvoiEnCours] = useState(false)
  const [enErreur, setEnErreur] = useState(false)

  if (etat.type !== 'connecte') return null

  async function quitter() {
    setEnErreur(false)
    setEnvoiEnCours(true)
    try {
      await deconnecter()
    } catch {
      setEnErreur(true)
    } finally {
      setEnvoiEnCours(false)
    }
  }

  return (
    <main className="page">
      <h1>Prédiction des dépenses</h1>
      <p>{etat.utilisateur.email}</p>
      {enErreur && (
        <p className="alerte" role="alert">
          {MESSAGE_GENERAL}
        </p>
      )}
      <button
        className="bouton bouton-secondaire"
        type="button"
        disabled={envoiEnCours}
        onClick={() => void quitter()}
      >
        Se déconnecter
      </button>
    </main>
  )
}

export default PageAccueil
