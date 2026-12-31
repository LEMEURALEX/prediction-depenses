import { Navigate, Outlet } from 'react-router'
import { useSession } from './contexteSession'
import EnTete from './EnTete'

function RoutePrivee() {
  const { etat } = useSession()
  if (etat.type !== 'connecte') return <Navigate to="/connexion" replace />
  return (
    <>
      <EnTete />
      <Outlet />
    </>
  )
}

export default RoutePrivee
