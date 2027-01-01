import { Link } from 'react-router'
import { ErreurApi } from '../commun/api'
import AccesDemonstration from './AccesDemonstration'
import { useSession } from './contexteSession'
import type { ErreursFormulaire } from '../commun/erreursFormulaire'
import FormulaireIdentifiants from './FormulaireIdentifiants'
import styles from './PageConnexion.module.css'

function traduireErreur(erreur: unknown): ErreursFormulaire | null {
  return erreur instanceof ErreurApi && erreur.statut === 401 && erreur.detail !== null
    ? { parChamp: {}, general: erreur.detail }
    : null
}

function PageConnexion() {
  const { etat, connecter } = useSession()
  const message = etat.type === 'anonyme' ? etat.message : undefined

  return (
    <main className="page">
      <h1>Connexion</h1>
      {message?.type === 'erreur' && (
        <p className="alerte" role="alert">
          {message.texte}
        </p>
      )}
      {message?.type === 'succes' && (
        <p className={styles.succes} role="status">
          {message.texte}
        </p>
      )}
      <section className="carte">
        <FormulaireIdentifiants
          libelleBouton="Se connecter"
          autoCompleteMotDePasse="current-password"
          envoyer={connecter}
          traduireErreur={traduireErreur}
        />
      </section>
      <AccesDemonstration />
      <p>
        Pas encore de compte ? <Link to="/inscription">Créer un compte</Link>
      </p>
    </main>
  )
}

export default PageConnexion
