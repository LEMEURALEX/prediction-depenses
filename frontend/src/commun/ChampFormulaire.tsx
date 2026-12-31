import type { ComponentProps } from 'react'
import CadreChamp from './CadreChamp'

interface Proprietes extends Omit<ComponentProps<'input'>, 'id'> {
  libelle: string
  erreurs?: string[]
}

function ChampFormulaire({ libelle, erreurs, ...proprietes }: Proprietes) {
  return (
    <CadreChamp libelle={libelle} erreurs={erreurs}>
      {(attributs) => <input {...proprietes} {...attributs} />}
    </CadreChamp>
  )
}

export default ChampFormulaire
