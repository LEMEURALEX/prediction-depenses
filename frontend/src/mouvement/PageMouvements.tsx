import { Link, useSearchParams } from 'react-router'
import { lireMois } from '../commun/dates'
import SelecteurMois from '../commun/SelecteurMois'
import { cheminCreation } from './chemins'
import ListeMouvements from './ListeMouvements'

function PageMouvements() {
  const [parametres, setParametres] = useSearchParams()
  const mois = lireMois(parametres.get('mois'))

  return (
    <main className="page page-large">
      <div className="entete-page">
        <h1>Mouvements</h1>
        <SelecteurMois mois={mois} changer={(nouveau) => setParametres({ mois: nouveau })} />
        <Link className="bouton" to={cheminCreation(mois)}>
          Ajouter un mouvement
        </Link>
      </div>
      <ListeMouvements key={mois} mois={mois} />
    </main>
  )
}

export default PageMouvements
