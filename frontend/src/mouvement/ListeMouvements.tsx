import { Link } from 'react-router'
import { formaterDate } from '../commun/dates'
import EchecLecture from '../commun/EchecLecture'
import { useLecture } from '../commun/useLecture'
import { cheminModification } from './chemins'
import { LIBELLES_CATEGORIE } from './libelles'
import styles from './ListeMouvements.module.css'
import { formaterMontantSigne } from './montant'
import type { MouvementResponse } from './types'

function decrirePeriode({ recurrence, dateMouvement, dateFin }: MouvementResponse): string {
  if (recurrence === 'PONCTUEL') return formaterDate(dateMouvement)
  return dateFin === null ? 'Chaque mois' : `Chaque mois, jusqu'au ${formaterDate(dateFin)}`
}

/** À afficher avec `key={mois}` : la réponse d'un mois quitté est ainsi ignorée. */
function ListeMouvements({ mois }: { mois: string }) {
  const { etat, reessayer } = useLecture<MouvementResponse[]>(`/api/mouvements?mois=${mois}`)

  if (etat.type === 'chargement') return <p role="status">Chargement…</p>
  if (etat.type === 'erreur') return <EchecLecture reessayer={reessayer} />
  if (etat.donnees.length === 0) return <p>Aucun mouvement ce mois-ci.</p>

  return (
    <ul className={styles.liste}>
      {etat.donnees.map((mouvement) => (
        <li className={`carte ${styles.ligne}`} key={mouvement.id}>
          <Link className={styles.libelle} to={cheminModification(mouvement.id, mois)}>
            {mouvement.libelle}
          </Link>
          <span
            className={`montant ${styles.montant} ${mouvement.sens === 'ENTREE' ? styles.entree : ''}`}
          >
            {formaterMontantSigne(mouvement.montant, mouvement.sens)}
          </span>
          <span className={styles.details}>
            {mouvement.categorie !== null && (
              <span className={styles.categorie}>{LIBELLES_CATEGORIE[mouvement.categorie]}</span>
            )}
            <span className={styles.periode}>{decrirePeriode(mouvement)}</span>
          </span>
        </li>
      ))}
    </ul>
  )
}

export default ListeMouvements
