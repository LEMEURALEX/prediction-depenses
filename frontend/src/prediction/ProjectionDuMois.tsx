import LigneCategorie from '../budget/LigneCategorie'
import type { Repartition } from '../budget/types'
import EchecLecture from '../commun/EchecLecture'
import { formaterMontant } from '../commun/montant'
import { useLecture } from '../commun/useLecture'
import type { Categorie } from '../mouvement/types'
import { decrireEcartPrevu } from './ecart'
import styles from './ProjectionDuMois.module.css'
import { decrireTendance } from './tendance'
import type { Prediction } from './types'

const CHAMPS: Record<Categorie, keyof Repartition> = {
  BESOIN: 'besoin',
  ENVIE: 'envie',
  EPARGNE: 'epargne',
}

/** À afficher avec `key={mois}` : la réponse d'un mois quitté est ainsi ignorée. */
function ProjectionDuMois({ mois }: { mois: string }) {
  const { etat, reessayer } = useLecture<Prediction>(`/api/prediction/${mois}`)

  if (etat.type === 'chargement') return <p role="status">Chargement…</p>
  if (etat.type === 'erreur') return <EchecLecture reessayer={reessayer} />

  const { budget, tendance } = etat.donnees
  const enDepassement = budget.reste < 0

  return (
    <>
      <div className={styles.reste}>
        <p className={styles.discret}>Reste prévu</p>
        <p className={`montant montant-principal ${enDepassement ? styles.negatif : ''}`}>
          {formaterMontant(budget.reste)}
        </p>
        <p className={`montant ${styles.discret}`}>
          sur {formaterMontant(budget.revenus)} de revenus fixes
        </p>
        {enDepassement && (
          <p className="alerte">Vos dépenses prévues dépassent vos revenus fixes</p>
        )}
      </div>
      <ul className={`carte ${styles.categories}`}>
        {tendance.map(({ categorie, moyennes }) => (
          <LigneCategorie
            key={categorie}
            categorie={CHAMPS[categorie]}
            budget={budget}
            decrire={decrireEcartPrevu}
          >
            <p className={`montant ${styles.tendance}`}>{decrireTendance(moyennes)}</p>
          </LigneCategorie>
        ))}
      </ul>
      {budget.revenus === 0 && (
        <p className={styles.invitation}>
          Vos revenus ponctuels ne sont pas comptés. Ajoutez un revenu fixe pour voir vos objectifs
        </p>
      )}
    </>
  )
}

export default ProjectionDuMois
