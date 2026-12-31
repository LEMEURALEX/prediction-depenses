import { Navigate, Route, Routes } from 'react-router'
import PageBudget from './budget/PageBudget'
import PageCreationMouvement from './mouvement/PageCreationMouvement'
import PageModificationMouvement from './mouvement/PageModificationMouvement'
import PageMouvements from './mouvement/PageMouvements'
import Navigation from './Navigation'
import PagePrevisions from './prediction/PagePrevisions'
import FournisseurSession from './utilisateur/FournisseurSession'
import PageConnexion from './utilisateur/PageConnexion'
import PageInscription from './utilisateur/PageInscription'
import RouteAnonyme from './utilisateur/RouteAnonyme'
import RoutePrivee from './utilisateur/RoutePrivee'
import VerificationSession from './utilisateur/VerificationSession'

function App() {
  return (
    <FournisseurSession>
      <VerificationSession>
        <Routes>
          <Route element={<RoutePrivee />}>
            <Route path="/" element={<Navigate to="/budget" replace />} />
            <Route element={<Navigation />}>
              <Route path="/budget" element={<PageBudget />} />
              <Route path="/mouvements" element={<PageMouvements />} />
              <Route path="/mouvements/nouveau" element={<PageCreationMouvement />} />
              <Route path="/mouvements/:id/modifier" element={<PageModificationMouvement />} />
              <Route path="/previsions" element={<PagePrevisions />} />
            </Route>
          </Route>
          <Route element={<RouteAnonyme />}>
            <Route path="/connexion" element={<PageConnexion />} />
            <Route path="/inscription" element={<PageInscription />} />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </VerificationSession>
    </FournisseurSession>
  )
}

export default App
