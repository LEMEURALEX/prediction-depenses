import CadreChamp from './CadreChamp'

interface Proprietes<T extends string> {
  libelle: string
  name: string
  valeur: T
  /** Texte affiché pour chaque valeur, dans l'ordre d'affichage. */
  options: Record<T, string>
  changer: (valeur: T) => void
  erreurs?: string[]
}

function ChampSelection<T extends string>({
  libelle,
  name,
  valeur,
  options,
  changer,
  erreurs,
}: Proprietes<T>) {
  return (
    <CadreChamp libelle={libelle} erreurs={erreurs}>
      {(attributs) => (
        <select
          {...attributs}
          name={name}
          value={valeur}
          onChange={(e) => changer(e.target.value as T)}
        >
          {(Object.keys(options) as T[]).map((option) => (
            <option key={option} value={option}>
              {options[option]}
            </option>
          ))}
        </select>
      )}
    </CadreChamp>
  )
}

export default ChampSelection
