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

/** `montant` et `dateMouvement` : null si le champ est vide, l'API le refuse avec son message. */
export interface MouvementRequest {
  libelle: string
  montant: number | null
  sens: Sens
  recurrence: Recurrence
  categorie: Categorie | null
  dateMouvement: string | null
  dateFin: string | null
}
