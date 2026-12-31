import { Link, useSearchParams } from 'react-router'
import { decalerMois, DERNIER_MOIS, formaterMois, lireMois, PREMIER_MOIS } from '../commun/dates'
import { cheminCreation } from './chemins'
import ListeMouvements from './ListeMouvements'
import styles from './PageMouvements.module.css'

function PageMouvements() {
  const [parametres, setParametres] = useSearchParams()
  const mois = lireMois(parametres.get('mois'))

  function changerMois(decalage: number) {
    setParametres({ mois: decalerMois(mois, decalage) })
  }

  return (
    <main className="page">
      <h1>Mouvements</h1>
      <div className={styles.mois}>
        <button
          className="bouton bouton-secondaire"
          type="button"
          aria-label="Mois précédent"
          disabled={mois === PREMIER_MOIS}
          onClick={() => changerMois(-1)}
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
          onClick={() => changerMois(1)}
        >
          ›
        </button>
      </div>
      <Link className="bouton" to={cheminCreation(mois)}>
        Ajouter un mouvement
      </Link>
      <ListeMouvements key={mois} mois={mois} />
    </main>
  )
}

export default PageMouvements
