import { useState } from 'react'
import { MESSAGE_GENERAL } from '../commun/erreursFormulaire'
import { useLecture } from '../commun/useLecture'
import { useSession } from './contexteSession'
import styles from './AccesDemonstration.module.css'

/** Affiché seulement si le backend propose la démonstration ; un échec de lecture n'est pas signalé. */
function AccesDemonstration() {
  const { connecterDemonstration } = useSession()
  const { etat } = useLecture<void>('/api/connexion/demonstration')
  const [enEchec, setEnEchec] = useState(false)
  const [envoiEnCours, setEnvoiEnCours] = useState(false)

  async function essayer() {
    setEnEchec(false)
    setEnvoiEnCours(true)
    try {
      await connecterDemonstration()
    } catch {
      setEnEchec(true)
    } finally {
      setEnvoiEnCours(false)
    }
  }

  // Une réponse 204 n'a pas de corps : toute autre réponse ne vient pas de cette route
  if (etat.type !== 'succes' || etat.donnees !== undefined) return null

  return (
    <div className={styles.acces}>
      {enEchec && (
        <p className="alerte" role="alert">
          {MESSAGE_GENERAL}
        </p>
      )}
      <button
        className="bouton bouton-secondaire"
        type="button"
        aria-describedby="avertissement-demonstration"
        disabled={envoiEnCours}
        onClick={() => void essayer()}
      >
        Essayer la démonstration
      </button>
      <p id="avertissement-demonstration" className={styles.avertissement}>
        Compte partagé entre tous les visiteurs, remis à zéro chaque nuit. N'y saisissez rien de
        personnel.
      </p>
    </div>
  )
}

export default AccesDemonstration
