import { formaterMoisCourt } from '../commun/dates'
import { calculerBarres } from './graphique'
import styles from './GraphiqueHistorique.module.css'
import type { BudgetMensuel } from './types'

// Dimensions du dessin, proches des pixels réels à 375 px : les étiquettes y restent lisibles
const LARGEUR_MOIS = 50
const LARGEUR_BARRE = 26
const LARGEUR_TRAIT = 40
const EPAISSEUR_TRAIT = 3
const HAUTEUR_BARRES = 150
/** Place du trait et des petits segments qui dépassent l'échelle. */
const MARGE_HAUTE = 10
const BASE = MARGE_HAUTE + HAUTEUR_BARRES
const HAUTEUR = BASE + 40

function GraphiqueHistorique({ historique }: { historique: BudgetMensuel[] }) {
  const largeur = historique.length * LARGEUR_MOIS

  return (
    <>
      {/* Masqué : le tableau donne les mêmes chiffres */}
      <svg className={styles.graphique} viewBox={`0 0 ${largeur} ${HAUTEUR}`} aria-hidden="true">
        <line className={styles.base} x1={0} x2={largeur} y1={BASE} y2={BASE} />
        {calculerBarres(historique, HAUTEUR_BARRES).map(({ mois, segments, revenus }, rang) => {
          const centre = (rang + 0.5) * LARGEUR_MOIS
          return (
            <g key={mois}>
              {segments.map(({ categorie, bas, haut }) => (
                <rect
                  key={categorie}
                  className={`${styles.segment} ${styles[categorie]}`}
                  x={centre - LARGEUR_BARRE / 2}
                  y={BASE - haut}
                  width={LARGEUR_BARRE}
                  height={haut - bas}
                />
              ))}
              <rect
                className={styles.revenus}
                x={centre - LARGEUR_TRAIT / 2}
                y={BASE - revenus - EPAISSEUR_TRAIT / 2}
                width={LARGEUR_TRAIT}
                height={EPAISSEUR_TRAIT}
              />
              <text className={styles.etiquette} x={centre} y={BASE + 18}>
                {formaterMoisCourt(mois)}
              </text>
              <text className={styles.etiquette} x={centre} y={BASE + 34}>
                {mois.slice(0, 4)}
              </text>
            </g>
          )
        })}
      </svg>
      <ul className={styles.legende}>
        <li>
          <span className={`${styles.pastille} ${styles.besoin}`} />
          Besoins (en bas)
        </li>
        <li>
          <span className={`${styles.pastille} ${styles.envie}`} />
          Envies (au milieu)
        </li>
        <li>
          <span className={`${styles.pastille} ${styles.epargne}`} />
          Épargne (en haut)
        </li>
        <li>
          <span className={styles.trait} />
          Revenus (trait)
        </li>
      </ul>
    </>
  )
}

export default GraphiqueHistorique
