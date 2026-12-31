import { formaterMois } from '../commun/dates'
import { formaterMontant } from '../commun/montant'
import styles from './TableauHistorique.module.css'
import type { BudgetMensuel } from './types'

function TableauHistorique({ historique }: { historique: BudgetMensuel[] }) {
  return (
    <details>
      <summary className={styles.titre}>Voir les chiffres</summary>
      {/* Focus possible : le cadre défile aussi au clavier */}
      <div className={styles.cadre} role="region" aria-label="Chiffres de l'historique" tabIndex={0}>
        <table className={`montant ${styles.tableau}`}>
          <thead>
            <tr>
              <th scope="col">Mois</th>
              <th scope="col">Revenus</th>
              <th scope="col">Besoins</th>
              <th scope="col">Envies</th>
              <th scope="col">Épargne</th>
              <th scope="col">Reste</th>
            </tr>
          </thead>
          <tbody>
            {historique.map(({ mois, revenus, reel, reste }) => (
              <tr key={mois}>
                <th scope="row">{formaterMois(mois)}</th>
                <td>{formaterMontant(revenus)}</td>
                <td>{formaterMontant(reel.besoin)}</td>
                <td>{formaterMontant(reel.envie)}</td>
                <td>{formaterMontant(reel.epargne)}</td>
                <td>{formaterMontant(reste)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </details>
  )
}

export default TableauHistorique
