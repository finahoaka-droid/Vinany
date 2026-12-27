export interface JetonCsrf {
  enTete: string
  jeton: string
}

export interface Compte {
  id: string
  identifiant: string
  /** Le mot de passe provisoire doit être remplacé avant toute autre action. */
  motDePasseAChanger: boolean
}

export const MOT_DE_PASSE_MIN = 12
export const MOT_DE_PASSE_MAX = 128
export const IDENTIFIANT_VALIDE = /^[a-z0-9][a-z0-9._-]{2,49}$/
