import { Link } from 'react-router'

function MouvementIntrouvable({ retour }: { retour: string }) {
  return (
    <>
      <p className="alerte" role="alert">
        Ce mouvement n'existe plus
      </p>
      <Link to={retour}>Retour à la liste</Link>
    </>
  )
}

export default MouvementIntrouvable
