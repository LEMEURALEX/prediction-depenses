import styles from './Historique.module.css'
import HistoriqueDesMois from './HistoriqueDesMois'

/** Budgets des six mois qui se terminent au mois affiché. */
function Historique({ mois }: { mois: string }) {
  return (
    <section className={styles.section} aria-labelledby="titre-historique">
      <h2 id="titre-historique" className={styles.titre}>
        Historique
      </h2>
      <HistoriqueDesMois key={mois} jusqua={mois} />
    </section>
  )
}

export default Historique
