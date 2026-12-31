import { decalerMois, DERNIER_MOIS, formaterMois, PREMIER_MOIS } from './dates'
import styles from './SelecteurMois.module.css'

interface Proprietes {
  mois: string
  changer: (mois: string) => void
}

function SelecteurMois({ mois, changer }: Proprietes) {
  return (
    <div className={styles.mois}>
      <button
        className="bouton bouton-secondaire"
        type="button"
        aria-label="Mois précédent"
        disabled={mois === PREMIER_MOIS}
        onClick={() => changer(decalerMois(mois, -1))}
      >
        ‹
      </button>
      <h2 className={styles.titre} aria-live="polite">
        {formaterMois(mois)}
      </h2>
      <button
        className="bouton bouton-secondaire"
        type="button"
        aria-label="Mois suivant"
        disabled={mois === DERNIER_MOIS}
        onClick={() => changer(decalerMois(mois, 1))}
      >
        ›
      </button>
    </div>
  )
}

export default SelecteurMois
