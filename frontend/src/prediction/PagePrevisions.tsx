import { useSearchParams } from 'react-router'
import { lireMois } from '../commun/dates'
import SelecteurMois from '../commun/SelecteurMois'

function PagePrevisions() {
  const [parametres, setParametres] = useSearchParams()
  const mois = lireMois(parametres.get('mois'))

  return (
    <main className="page">
      <h1>Prévisions</h1>
      <SelecteurMois mois={mois} changer={(nouveau) => setParametres({ mois: nouveau })} />
    </main>
  )
}

export default PagePrevisions
