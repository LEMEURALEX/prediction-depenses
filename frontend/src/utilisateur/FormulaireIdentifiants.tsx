import { useState, type SubmitEvent } from 'react'
import ChampFormulaire from '../commun/ChampFormulaire'
import { AUCUNE_ERREUR, repartirErreurs, type ErreursFormulaire } from '../commun/erreursFormulaire'
import type { ConnexionRequest } from './types'

interface Proprietes {
  libelleBouton: string
  autoCompleteMotDePasse: 'current-password' | 'new-password'
  envoyer: (identifiants: ConnexionRequest) => Promise<void>
  /** Erreurs propres à la page, ou null pour le traitement commun. */
  traduireErreur: (erreur: unknown) => ErreursFormulaire | null
}

const CHAMPS = ['email', 'motDePasse']

function FormulaireIdentifiants({
  libelleBouton,
  autoCompleteMotDePasse,
  envoyer,
  traduireErreur,
}: Proprietes) {
  const [email, setEmail] = useState('')
  const [motDePasse, setMotDePasse] = useState('')
  const [erreurs, setErreurs] = useState(AUCUNE_ERREUR)
  const [envoiEnCours, setEnvoiEnCours] = useState(false)

  async function soumettre(evenement: SubmitEvent<HTMLFormElement>) {
    evenement.preventDefault()
    setErreurs(AUCUNE_ERREUR)
    setEnvoiEnCours(true)
    try {
      await envoyer({ email, motDePasse })
    } catch (erreur) {
      setErreurs(traduireErreur(erreur) ?? repartirErreurs(erreur, CHAMPS))
    } finally {
      setEnvoiEnCours(false)
    }
  }

  // noValidate : le backend valide. post : même sans JavaScript, le mot de passe n'irait pas dans l'URL
  return (
    <form className="formulaire" method="post" noValidate onSubmit={(e) => void soumettre(e)}>
      <ChampFormulaire
        libelle="Adresse e-mail"
        name="email"
        type="email"
        autoComplete="email"
        value={email}
        onChange={(e) => setEmail(e.target.value)}
        erreurs={erreurs.parChamp.email}
      />
      <ChampFormulaire
        libelle="Mot de passe"
        name="motDePasse"
        type="password"
        autoComplete={autoCompleteMotDePasse}
        value={motDePasse}
        onChange={(e) => setMotDePasse(e.target.value)}
        erreurs={erreurs.parChamp.motDePasse}
      />
      {erreurs.general !== null && (
        <p className="alerte" role="alert">
          {erreurs.general}
        </p>
      )}
      <button className="bouton" type="submit" disabled={envoiEnCours}>
        {libelleBouton}
      </button>
    </form>
  )
}

export default FormulaireIdentifiants
