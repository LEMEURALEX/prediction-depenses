import { useSearchParams } from 'react-router'
import { lireMois } from '../commun/dates'
import SelecteurMois from '../commun/SelecteurMois'
import BudgetDuMois from './BudgetDuMois'

function PageBudget() {
  const [parametres, setParametres] = useSearchParams()
  const mois = lireMois(parametres.get('mois'))

  return (
    <main className="page page-large">
      <div className="entete-page">
        <h1>Budget</h1>
        <SelecteurMois mois={mois} changer={(nouveau) => setParametres({ mois: nouveau })} />
      </div>
      <BudgetDuMois key={mois} mois={mois} />
    </main>
  )
}

export default PageBudget
