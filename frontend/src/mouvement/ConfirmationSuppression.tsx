import { useId, useState } from 'react'
import { MESSAGE_GENERAL } from '../commun/erreursFormulaire'
import type { Operation } from '../commun/useOperation'
import styles from './ConfirmationSuppression.module.css'

interface Proprietes {
  fixe: boolean
  operation: Operation
  envoyer: (signal: AbortSignal) => Promise<void>
  reussir: () => void
}

type Etape = 'initiale' | 'confirmation' | 'annulee'

function ConfirmationSuppression({ fixe, operation, envoyer, reussir }: Proprietes) {
  const [etape, setEtape] = useState<Etape>('initiale')
  const [enErreur, setEnErreur] = useState(false)
  const idQuestion = useId()
  const idPrecision = useId()

  // autoFocus : le bouton activé disparaît à chaque étape, le focus du clavier serait perdu
  if (etape !== 'confirmation') {
    return (
      <button
        className="bouton bouton-secondaire"
        type="button"
        autoFocus={etape === 'annulee'}
        disabled={operation.enCours}
        onClick={() => setEtape('confirmation')}
      >
        Supprimer
      </button>
    )
  }

  function confirmer() {
    setEnErreur(false)
    void operation.executer(envoyer, reussir, () => setEnErreur(true))
  }

  function annuler() {
    setEnErreur(false)
    setEtape('annulee')
  }

  return (
    <div
      className={`carte ${styles.confirmation}`}
      role="group"
      aria-labelledby={idQuestion}
      aria-describedby={fixe ? idPrecision : undefined}
    >
      <p className={styles.texte} id={idQuestion}>
        Supprimer ce mouvement ?
      </p>
      {fixe && (
        <p className={styles.texte} id={idPrecision}>
          Il disparaîtra aussi des mois passés. Pour l'arrêter, indiquez plutôt une date de fin
        </p>
      )}
      {enErreur && (
        <p className="alerte" role="alert">
          {MESSAGE_GENERAL}
        </p>
      )}
      <button
        className="bouton bouton-secondaire"
        type="button"
        autoFocus
        disabled={operation.enCours}
        onClick={annuler}
      >
        Ne pas supprimer
      </button>
      <button className="bouton" type="button" disabled={operation.enCours} onClick={confirmer}>
        Confirmer la suppression
      </button>
    </div>
  )
}

export default ConfirmationSuppression
