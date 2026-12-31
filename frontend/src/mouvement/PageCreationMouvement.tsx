import { useState } from 'react'
import { useLocation, useNavigate, useSearchParams } from 'react-router'
import { post } from '../commun/api'
import { extraireMois, lireDateDuJour, lireMois } from '../commun/dates'
import { useOperation } from '../commun/useOperation'
import { cheminRetour } from './chemins'
import FormulaireMouvement, { type SaisieMouvement } from './FormulaireMouvement'
import type { MouvementResponse, Sens } from './types'

function createSaisie(sens: Sens): SaisieMouvement {
  return {
    libelle: '',
    montant: '',
    sens,
    recurrence: 'PONCTUEL',
    categorie: '',
    dateMouvement: lireDateDuJour(),
    dateFin: '',
  }
}

function PageCreationMouvement() {
  const [parametres] = useSearchParams()
  const { state: etat } = useLocation()
  const [saisieInitiale] = useState(() =>
    createSaisie(parametres.get('sens') === 'ENTREE' ? 'ENTREE' : 'DEPENSE'),
  )
  const navigate = useNavigate()
  const operation = useOperation()

  return (
    <main className="page">
      <h1>Nouveau mouvement</h1>
      <section className="carte">
        <FormulaireMouvement
          saisieInitiale={saisieInitiale}
          libelleBouton="Ajouter"
          retour={cheminRetour(etat, lireMois(parametres.get('mois')))}
          operation={operation}
          envoyer={(request, signal) =>
            post<MouvementResponse>('/api/mouvements', request, { signal })
          }
          // replace : « Précédent » ne doit pas rouvrir le formulaire déjà envoyé
          reussir={({ dateMouvement }) =>
            void navigate(cheminRetour(etat, extraireMois(dateMouvement)), { replace: true })
          }
        />
      </section>
    </main>
  )
}

export default PageCreationMouvement
