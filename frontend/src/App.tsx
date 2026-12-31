import { Navigate, Route, Routes } from 'react-router'
import FournisseurSession from './utilisateur/FournisseurSession'
import PageAccueil from './utilisateur/PageAccueil'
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
            <Route path="/" element={<PageAccueil />} />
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
