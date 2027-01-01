import { useSearchParams } from 'react-router'
import Historique from '../budget/Historique'
import { lireMois } from '../commun/dates'
import SelecteurMois from '../commun/SelecteurMois'
import Projection from './Projection'

function PagePrevisions() {
  const [parametres, setParametres] = useSearchParams()
  const mois = lireMois(parametres.get('mois'))

  return (
    <main className="page page-large">
      <div className="entete-page">
        <h1>Prévisions</h1>
        <SelecteurMois mois={mois} changer={(nouveau) => setParametres({ mois: nouveau })} />
      </div>
      <div className="colonnes">
        <Projection mois={mois} />
        <Historique mois={mois} />
      </div>
    </main>
  )
}

export default PagePrevisions
