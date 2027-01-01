import { Link } from 'react-router'
import EchecLecture from '../commun/EchecLecture'
import { formaterMontant } from '../commun/montant'
import { useLecture } from '../commun/useLecture'
import { cheminCreation, type EtatCreation } from '../mouvement/chemins'
import styles from './BudgetDuMois.module.css'
import { CHEMIN_BUDGET } from './chemins'
import LigneCategorie from './LigneCategorie'
import type { BudgetMensuel } from './types'

const RETOUR_AU_BUDGET: EtatCreation = { retour: CHEMIN_BUDGET }

/** À afficher avec `key={mois}` : la réponse d'un mois quitté est ainsi ignorée. */
function BudgetDuMois({ mois }: { mois: string }) {
  const { etat, reessayer } = useLecture<BudgetMensuel>(`/api/budget/${mois}`)

  if (etat.type === 'chargement') return <p role="status">Chargement…</p>
  if (etat.type === 'erreur') return <EchecLecture reessayer={reessayer} />

  const budget = etat.donnees
  const enDepassement = budget.reste < 0

  return (
    <div className="colonnes">
      <section className={styles.reste}>
        <p className={styles.discret}>Reste ce mois-ci</p>
        <p className={`montant montant-principal ${enDepassement ? styles.negatif : ''}`}>
          {formaterMontant(budget.reste)}
        </p>
        <p className={`montant ${styles.discret}`}>
          sur {formaterMontant(budget.revenus)} de revenus
        </p>
        {enDepassement && <p className="alerte">Vos dépenses dépassent vos revenus</p>}
      </section>
      <ul className={`carte ${styles.categories}`}>
        <LigneCategorie categorie="besoin" budget={budget} />
        <LigneCategorie categorie="envie" budget={budget} />
        <LigneCategorie categorie="epargne" budget={budget} />
      </ul>
      {budget.revenus === 0 && (
        <div className={styles.invitation}>
          <p className={styles.texte}>Ajoutez un revenu pour voir vos objectifs</p>
          <Link className="bouton" to={cheminCreation(mois, 'ENTREE')} state={RETOUR_AU_BUDGET}>
            Ajouter un revenu
          </Link>
        </div>
      )}
    </div>
  )
}

export default BudgetDuMois
