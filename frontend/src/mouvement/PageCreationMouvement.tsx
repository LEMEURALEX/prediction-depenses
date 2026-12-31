import { useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router'
import { post } from '../commun/api'
import { extraireMois, lireDateDuJour, lireMois } from '../commun/dates'
import { useOperation } from '../commun/useOperation'
import { cheminListe } from './chemins'
import FormulaireMouvement, { type SaisieMouvement } from './FormulaireMouvement'
import type { MouvementResponse } from './types'

function createSaisie(): SaisieMouvement {
  return {
    libelle: '',
    montant: '',
    sens: 'DEPENSE',
    recurrence: 'PONCTUEL',
    categorie: '',
    dateMouvement: lireDateDuJour(),
    dateFin: '',
  }
}

function PageCreationMouvement() {
  const [saisieInitiale] = useState(createSaisie)
  const [parametres] = useSearchParams()
  const navigate = useNavigate()
  const operation = useOperation()

  return (
    <main className="page">
      <h1>Nouveau mouvement</h1>
      <section className="carte">
        <FormulaireMouvement
          saisieInitiale={saisieInitiale}
          libelleBouton="Ajouter"
          retour={cheminListe(lireMois(parametres.get('mois')))}
          operation={operation}
          envoyer={(request, signal) =>
            post<MouvementResponse>('/api/mouvements', request, { signal })
          }
          // replace : « Précédent » ne doit pas rouvrir le formulaire déjà envoyé
          reussir={({ dateMouvement }) =>
            void navigate(cheminListe(extraireMois(dateMouvement)), { replace: true })
          }
        />
      </section>
    </main>
  )
}

export default PageCreationMouvement
