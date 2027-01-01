import { NavLink, Outlet, useSearchParams } from 'react-router'
import { cheminBudget } from './budget/chemins'
import { lireMois } from './commun/dates'
import { cheminListe } from './mouvement/chemins'
import styles from './Navigation.module.css'
import { cheminPrevisions } from './prediction/chemins'
import EnTete from './utilisateur/EnTete'

/** Mise en page des pages connectées : en-tête avec les onglets, puis page affichée. */
function Navigation() {
  const [parametres] = useSearchParams()
  const mois = lireMois(parametres.get('mois'))

  // NavLink pose aria-current="page" sur l'onglet actif, sous-pages comprises
  return (
    <>
      <EnTete>
        <nav className={styles.navigation} aria-label="Navigation principale">
          <NavLink className={styles.onglet} to={cheminBudget(mois)}>
            Budget
          </NavLink>
          <NavLink className={styles.onglet} to={cheminListe(mois)}>
            Mouvements
          </NavLink>
          <NavLink className={styles.onglet} to={cheminPrevisions(mois)}>
            Prévisions
          </NavLink>
        </nav>
      </EnTete>
      <div className={styles.contenu}>
        <Outlet />
      </div>
    </>
  )
}

export default Navigation
