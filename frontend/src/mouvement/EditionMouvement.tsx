import { useState } from 'react'
import { useNavigate } from 'react-router'
import { ErreurApi, put, supprimer } from '../commun/api'
import EchecLecture from '../commun/EchecLecture'
import { useLecture } from '../commun/useLecture'
import { useOperation } from '../commun/useOperation'
import ConfirmationSuppression from './ConfirmationSuppression'
import FormulaireMouvement, { type SaisieMouvement } from './FormulaireMouvement'
import { ecrireMontant } from './montant'
import MouvementIntrouvable from './MouvementIntrouvable'
import type { MouvementResponse } from './types'

interface Proprietes {
  id: string
  /** Liste du mois d'où vient l'utilisateur. */
  retour: string
}

function createSaisie(mouvement: MouvementResponse): SaisieMouvement {
  return {
    libelle: mouvement.libelle,
    montant: ecrireMontant(mouvement.montant),
    sens: mouvement.sens,
    recurrence: mouvement.recurrence,
    categorie: mouvement.categorie ?? '',
    dateMouvement: mouvement.dateMouvement,
    dateFin: mouvement.dateFin ?? '',
  }
}

function estIntrouvable(erreur: unknown): boolean {
  return erreur instanceof ErreurApi && erreur.statut === 404
}

/** À afficher avec `key={id}`. */
function EditionMouvement({ id, retour }: Proprietes) {
  // Encodé : un « / » dans l'URL ne doit pas mener à un autre endpoint
  const chemin = `/api/mouvements/${encodeURIComponent(id)}`
  const { etat, reessayer } = useLecture<MouvementResponse>(chemin)
  const [disparu, setDisparu] = useState(false)
  const operation = useOperation()
  const navigate = useNavigate()

  if (disparu || (etat.type === 'erreur' && estIntrouvable(etat.erreur))) {
    return <MouvementIntrouvable retour={retour} />
  }
  if (etat.type === 'chargement') return <p role="status">Chargement…</p>
  if (etat.type === 'erreur') return <EchecLecture reessayer={reessayer} />

  const mouvement = etat.donnees
  const estFixe = mouvement.recurrence === 'FIXE'

  /** Le mouvement a pu être supprimé depuis un autre onglet. */
  function signalerDisparition(erreur: unknown): never {
    if (estIntrouvable(erreur)) setDisparu(true)
    throw erreur
  }

  function revenirALaListe() {
    void navigate(retour, { replace: true })
  }

  return (
    <>
      {estFixe && (
        <p>Cette modification s'applique à tous les mois, y compris passés</p>
      )}
      <section className="carte">
        <FormulaireMouvement
          saisieInitiale={createSaisie(mouvement)}
          libelleBouton="Enregistrer"
          retour={retour}
          operation={operation}
          envoyer={(request, signal) =>
            put<MouvementResponse>(chemin, request, { signal }).catch(signalerDisparition)
          }
          reussir={revenirALaListe}
        />
      </section>
      <ConfirmationSuppression
        fixe={estFixe}
        operation={operation}
        envoyer={(signal) => supprimer(chemin, { signal }).catch(signalerDisparition)}
        reussir={revenirALaListe}
      />
    </>
  )
}

export default EditionMouvement
