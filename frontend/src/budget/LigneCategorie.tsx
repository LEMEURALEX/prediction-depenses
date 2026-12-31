import { formaterMontant } from '../commun/montant'
import { calculerRemplissage } from './barre'
import { decrireEcart } from './ecart'
import styles from './LigneCategorie.module.css'
import type { BudgetMensuel, Repartition } from './types'

const TITRES: Record<keyof Repartition, string> = {
  besoin: 'Besoins (50 %)',
  envie: 'Envies (30 %)',
  epargne: 'Épargne (20 %)',
}

interface Proprietes {
  categorie: keyof Repartition
  budget: BudgetMensuel
}

function LigneCategorie({ categorie, budget }: Proprietes) {
  const reel = budget.reel[categorie]
  const cible = budget.cible[categorie]
  const ecart = decrireEcart(categorie, budget.ecart[categorie])
  // Sans revenu, il n'y a pas d'objectif à comparer
  const avecObjectif = budget.revenus !== 0

  return (
    <li className={styles.ligne}>
      <div className={styles.entete}>
        <h3 className={styles.titre}>{TITRES[categorie]}</h3>
        <p className={`montant ${styles.montants}`}>
          <span>{formaterMontant(reel)}</span>
          {avecObjectif && <span className={styles.cible}> / {formaterMontant(cible)}</span>}
        </p>
      </div>
      {avecObjectif && (
        <>
          {/* Masquée : les montants et la phrase portent déjà l'information */}
          <progress
            className={`${styles.barre} ${styles[categorie]}`}
            aria-hidden="true"
            max={100}
            value={calculerRemplissage(reel, cible)}
          />
          <p className={`montant ${styles.ecart} ${styles[ecart.etat]}`}>{ecart.texte}</p>
        </>
      )}
    </li>
  )
}

export default LigneCategorie
