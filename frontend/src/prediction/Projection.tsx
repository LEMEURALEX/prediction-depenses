import { decalerMois, DERNIER_MOIS, formaterMois } from '../commun/dates'
import styles from './Projection.module.css'
import ProjectionDuMois from './ProjectionDuMois'

/** Projection du mois qui suit le mois affiché. */
function Projection({ mois }: { mois: string }) {
  if (mois === DERNIER_MOIS) {
    return (
      <section className={styles.section} aria-labelledby="titre-projection">
        <h2 id="titre-projection" className={styles.titre}>
          Projection
        </h2>
        <p className={styles.texte}>Aucune projection au-delà de {formaterMois(DERNIER_MOIS)}</p>
      </section>
    )
  }

  const moisPredit = decalerMois(mois, 1)
  return (
    <section className={styles.section} aria-labelledby="titre-projection">
      <h2 id="titre-projection" className={styles.titre}>
        Projection : {formaterMois(moisPredit)}
      </h2>
      <ProjectionDuMois key={moisPredit} mois={moisPredit} />
      <p className={styles.calcul}>
        Calcul : mouvements fixes du mois et moyenne de vos dépenses ponctuelles sur les trois mois
        précédents. Les revenus ponctuels ne sont pas comptés. Avec moins de trois mois complets de
        données, la prévision est sous-estimée.
      </p>
    </section>
  )
}

export default Projection
