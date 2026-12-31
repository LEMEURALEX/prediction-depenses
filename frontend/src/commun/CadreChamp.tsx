import { useId, type ReactNode } from 'react'

interface AttributsControle {
  id: string
  'aria-invalid': boolean
  'aria-describedby': string | undefined
}

interface Proprietes {
  libelle: string
  erreurs?: string[]
  /** Affiche le contrôle avec les attributs qui le relient à son libellé et à ses erreurs. */
  children: (attributs: AttributsControle) => ReactNode
}

function CadreChamp({ libelle, erreurs = [], children }: Proprietes) {
  const id = useId()
  const idErreurs = `${id}-erreurs`
  const enErreur = erreurs.length > 0

  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      {children({
        id,
        'aria-invalid': enErreur,
        'aria-describedby': enErreur ? idErreurs : undefined,
      })}
      {enErreur && (
        <div id={idErreurs}>
          {erreurs.map((erreur) => (
            <p className="champ-erreur" key={erreur}>
              {erreur}
            </p>
          ))}
        </div>
      )}
    </div>
  )
}

export default CadreChamp
