export type Sens = 'ENTREE' | 'DEPENSE'
export type Recurrence = 'FIXE' | 'PONCTUEL'
export type Categorie = 'BESOIN' | 'ENVIE' | 'EPARGNE'

export interface MouvementResponse {
  id: number | null
  libelle: string
  montant: number
  sens: Sens
  recurrence: Recurrence
  categorie: Categorie | null
  dateMouvement: string
  dateFin: string | null
}
