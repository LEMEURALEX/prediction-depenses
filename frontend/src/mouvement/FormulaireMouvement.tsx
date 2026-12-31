import { useState, type SubmitEvent } from 'react'
import { Link } from 'react-router'
import ChampFormulaire from '../commun/ChampFormulaire'
import ChampSelection from '../commun/ChampSelection'
import { AUCUNE_ERREUR, repartirErreurs } from '../commun/erreursFormulaire'
import type { Operation } from '../commun/useOperation'
import { LIBELLES_CATEGORIE, LIBELLES_RECURRENCE, LIBELLES_SENS } from './libelles'
import { lireMontant } from './montant'
import type { Categorie, MouvementRequest, MouvementResponse, Recurrence, Sens } from './types'

/** Valeurs des champs, telles qu'affichées. */
export interface SaisieMouvement {
  libelle: string
  montant: string
  sens: Sens
  recurrence: Recurrence
  categorie: Categorie | ''
  dateMouvement: string
  dateFin: string
}

interface Proprietes {
  saisieInitiale: SaisieMouvement
  libelleBouton: string
  /** Adresse du lien « Annuler ». */
  retour: string
  operation: Operation
  envoyer: (request: MouvementRequest, signal: AbortSignal) => Promise<MouvementResponse>
  reussir: (mouvement: MouvementResponse) => void
}

const OPTIONS_CATEGORIE = { '': 'Choisissez une catégorie', ...LIBELLES_CATEGORIE }
/** Limite l'année à quatre chiffres dans le sélecteur du navigateur. */
const DATE_MAX = '9999-12-31'

/** Une date saisie en partie est lue comme vide : sans contrôle, elle serait perdue sans avertissement. */
function trouverDatesIncompletes(formulaire: HTMLFormElement): string[] {
  return ['dateMouvement', 'dateFin'].filter((nom) => {
    const champ = formulaire.elements.namedItem(nom)
    return champ instanceof HTMLInputElement && champ.validity.badInput
  })
}

function FormulaireMouvement({
  saisieInitiale,
  libelleBouton,
  retour,
  operation,
  envoyer,
  reussir,
}: Proprietes) {
  const [saisie, setSaisie] = useState(saisieInitiale)
  const [erreurs, setErreurs] = useState(AUCUNE_ERREUR)
  const estDepense = saisie.sens === 'DEPENSE'
  const estFixe = saisie.recurrence === 'FIXE'

  function updateSaisie(changement: Partial<SaisieMouvement>) {
    setSaisie((precedente) => ({ ...precedente, ...changement }))
  }

  function soumettre(evenement: SubmitEvent<HTMLFormElement>) {
    evenement.preventDefault()

    const parChamp: Record<string, string[]> = {}
    const montant = lireMontant(saisie.montant)
    if ('erreur' in montant) parChamp.montant = [montant.erreur]
    for (const nom of trouverDatesIncompletes(evenement.currentTarget)) {
      parChamp[nom] = ['la date est incomplète']
    }
    setErreurs({ parChamp, general: null })
    if ('erreur' in montant || Object.keys(parChamp).length > 0) return

    const request: MouvementRequest = {
      libelle: saisie.libelle,
      montant: montant.valeur,
      sens: saisie.sens,
      recurrence: saisie.recurrence,
      categorie: estDepense ? saisie.categorie || null : null,
      dateMouvement: saisie.dateMouvement || null,
      dateFin: estFixe ? saisie.dateFin || null : null,
    }
    const champsAffiches = [
      'libelle',
      'montant',
      'sens',
      'recurrence',
      'dateMouvement',
      ...(estDepense ? ['categorie'] : []),
      ...(estFixe ? ['dateFin'] : []),
    ]
    void operation.executer(
      (signal) => envoyer(request, signal),
      reussir,
      (erreur) => setErreurs(repartirErreurs(erreur, champsAffiches)),
    )
  }

  // noValidate : le backend valide. post : même sans JavaScript, la saisie n'irait pas dans l'URL
  return (
    <form className="formulaire" method="post" noValidate onSubmit={soumettre}>
      <ChampFormulaire
        libelle="Libellé"
        name="libelle"
        autoComplete="off"
        value={saisie.libelle}
        onChange={(e) => updateSaisie({ libelle: e.target.value })}
        erreurs={erreurs.parChamp.libelle}
      />
      <ChampFormulaire
        libelle="Montant (€)"
        name="montant"
        inputMode="decimal"
        autoComplete="off"
        value={saisie.montant}
        onChange={(e) => updateSaisie({ montant: e.target.value })}
        erreurs={erreurs.parChamp.montant}
      />
      <ChampSelection
        libelle="Sens"
        name="sens"
        valeur={saisie.sens}
        options={LIBELLES_SENS}
        changer={(sens) => updateSaisie({ sens })}
        erreurs={erreurs.parChamp.sens}
      />
      {estDepense && (
        <ChampSelection
          libelle="Catégorie"
          name="categorie"
          valeur={saisie.categorie}
          options={OPTIONS_CATEGORIE}
          changer={(categorie) => updateSaisie({ categorie })}
          erreurs={erreurs.parChamp.categorie}
        />
      )}
      <ChampSelection
        libelle="Récurrence"
        name="recurrence"
        valeur={saisie.recurrence}
        options={LIBELLES_RECURRENCE}
        changer={(recurrence) => updateSaisie({ recurrence })}
        erreurs={erreurs.parChamp.recurrence}
      />
      <ChampFormulaire
        libelle="Date"
        name="dateMouvement"
        type="date"
        max={DATE_MAX}
        value={saisie.dateMouvement}
        onChange={(e) => updateSaisie({ dateMouvement: e.target.value })}
        erreurs={erreurs.parChamp.dateMouvement}
      />
      {estFixe && (
        <ChampFormulaire
          libelle="Date de fin (facultative)"
          name="dateFin"
          type="date"
          max={DATE_MAX}
          value={saisie.dateFin}
          onChange={(e) => updateSaisie({ dateFin: e.target.value })}
          erreurs={erreurs.parChamp.dateFin}
        />
      )}
      {erreurs.general !== null && (
        <p className="alerte" role="alert">
          {erreurs.general}
        </p>
      )}
      <button className="bouton" type="submit" disabled={operation.enCours}>
        {libelleBouton}
      </button>
      <Link className="bouton bouton-secondaire" to={retour}>
        Annuler
      </Link>
    </form>
  )
}

export default FormulaireMouvement
