import { useEffect } from 'react'
import { Link } from 'react-router'
import { ErreurApi } from '../commun/api'
import { useSession } from './contexteSession'
import type { ErreursFormulaire } from '../commun/erreursFormulaire'
import FormulaireIdentifiants from './FormulaireIdentifiants'

function traduireErreur(erreur: unknown): ErreursFormulaire | null {
  return erreur instanceof ErreurApi && erreur.statut === 409
    ? { parChamp: { email: ['Cette adresse e-mail est déjà utilisée'] }, general: null }
    : null
}

function PageInscription() {
  const { inscrire, effacerMessage } = useSession()

  // Le message de la page de connexion ne doit pas réapparaître au retour
  useEffect(effacerMessage, [effacerMessage])

  return (
    <main className="page">
      <h1>Inscription</h1>
      <section className="carte">
        <FormulaireIdentifiants
          libelleBouton="Créer mon compte"
          autoCompleteMotDePasse="new-password"
          envoyer={inscrire}
          traduireErreur={traduireErreur}
        />
      </section>
      <p>
        Déjà un compte ? <Link to="/connexion">Se connecter</Link>
      </p>
    </main>
  )
}

export default PageInscription
