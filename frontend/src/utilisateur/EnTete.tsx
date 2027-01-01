import { useState, type ReactNode } from 'react'
import { MESSAGE_GENERAL } from '../commun/erreursFormulaire'
import { useSession } from './contexteSession'
import styles from './EnTete.module.css'

/** En-tête des pages connectées ; `children` : onglets, entre l'identité et la déconnexion. */
function EnTete({ children }: { children: ReactNode }) {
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
    <header className={styles.entete}>
      <div className={styles.identite}>
        <strong>Prédiction des dépenses</strong>
        <span className={styles.email}>{etat.utilisateur.email}</span>
      </div>
      {children}
      <button
        className={`bouton bouton-secondaire ${styles.deconnexion}`}
        type="button"
        disabled={envoiEnCours}
        onClick={() => void quitter()}
      >
        Se déconnecter
      </button>
      {enErreur && (
        <p className={`alerte ${styles.erreur}`} role="alert">
          {MESSAGE_GENERAL}
        </p>
      )}
    </header>
  )
}

export default EnTete
