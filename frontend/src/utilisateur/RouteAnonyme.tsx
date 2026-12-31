import { Navigate, Outlet } from 'react-router'
import { useSession } from './contexteSession'

function RouteAnonyme() {
  const { etat } = useSession()
  return etat.type === 'connecte' ? <Navigate to="/" replace /> : <Outlet />
}

export default RouteAnonyme
