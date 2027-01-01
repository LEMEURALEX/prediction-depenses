import { Navigate, Outlet } from 'react-router'
import { useSession } from './contexteSession'

/** Réserve ses sous-routes aux utilisateurs connectés. */
function RoutePrivee() {
  const { etat } = useSession()
  if (etat.type !== 'connecte') return <Navigate to="/connexion" replace />
  return <Outlet />
}

export default RoutePrivee
