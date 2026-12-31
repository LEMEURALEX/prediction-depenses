import { MESSAGE_GENERAL } from './erreursFormulaire'

function EchecLecture({ reessayer }: { reessayer: () => void }) {
  return (
    <>
      <p className="alerte" role="alert">
        {MESSAGE_GENERAL}
      </p>
      <button className="bouton" type="button" onClick={reessayer}>
        Réessayer
      </button>
    </>
  )
}

export default EchecLecture
