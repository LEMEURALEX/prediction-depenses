import { useId, type ComponentProps } from 'react'

interface Proprietes extends Omit<ComponentProps<'input'>, 'id'> {
  libelle: string
  erreurs?: string[]
}

function ChampFormulaire({ libelle, erreurs = [], ...proprietes }: Proprietes) {
  const id = useId()
  const idErreurs = `${id}-erreurs`
  const enErreur = erreurs.length > 0

  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <input
        {...proprietes}
        id={id}
        aria-invalid={enErreur}
        aria-describedby={enErreur ? idErreurs : undefined}
      />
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

export default ChampFormulaire
