import { useParams, useSearchParams } from 'react-router'
import { lireMois } from '../commun/dates'
import { cheminListe } from './chemins'
import EditionMouvement from './EditionMouvement'

function PageModificationMouvement() {
  const { id = '' } = useParams()
  const [parametres] = useSearchParams()

  return (
    <main className="page">
      <h1>Modifier le mouvement</h1>
      {/* key : la saisie d'un mouvement ne doit jamais être envoyée à un autre */}
      <EditionMouvement
        key={id}
        id={id}
        retour={cheminListe(lireMois(parametres.get('mois')))}
      />
    </main>
  )
}

export default PageModificationMouvement
