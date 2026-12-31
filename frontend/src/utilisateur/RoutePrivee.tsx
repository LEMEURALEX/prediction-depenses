import { Navigate, Outlet } from 'react-router'
import { useSession } from './contexteSession'

function RoutePrivee() {
  const { etat } = useSession()
  return etat.type === 'connecte' ? <Outlet /> : <Navigate to="/connexion" replace />
}

export default RoutePrivee
