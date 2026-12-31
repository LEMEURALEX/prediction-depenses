import EchecLecture from '../commun/EchecLecture'
import { useLecture } from '../commun/useLecture'
import GraphiqueHistorique from './GraphiqueHistorique'
import styles from './HistoriqueDesMois.module.css'
import TableauHistorique from './TableauHistorique'
import type { BudgetMensuel } from './types'

const NOMBRE_MOIS = 6

function estVide({ revenus, reel }: BudgetMensuel): boolean {
  return revenus === 0 && reel.besoin === 0 && reel.envie === 0 && reel.epargne === 0
}

/** À afficher avec `key={jusqua}` : la réponse d'un mois quitté est ainsi ignorée. */
function HistoriqueDesMois({ jusqua }: { jusqua: string }) {
  const { etat, reessayer } = useLecture<BudgetMensuel[]>(
    `/api/budget/historique?jusqua=${jusqua}&nombreMois=${NOMBRE_MOIS}`,
  )

  if (etat.type === 'chargement') return <p role="status">Chargement…</p>
  if (etat.type === 'erreur') return <EchecLecture reessayer={reessayer} />

  const historique = etat.donnees
  if (historique.every(estVide)) return <p className={styles.vide}>Pas encore d'historique</p>

  return (
    <div className={`carte ${styles.historique}`}>
      <GraphiqueHistorique historique={historique} />
      <TableauHistorique historique={historique} />
    </div>
  )
}

export default HistoriqueDesMois
