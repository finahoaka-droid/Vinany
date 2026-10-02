import { BaseModel } from './BaseModel'
import { type EntitySearchField } from './EntityModel'

export interface IModelesRegressionFacebook {
  id?: number
  nomModele?: string
  typeModele?: string
  variableCible?: string
  mse?: number
  r2?: number
  dateEntrainement?: Date
  modeleBinaire?: Uint8Array
}

export class ModelesRegressionFacebook extends BaseModel implements IModelesRegressionFacebook {
  id?: number
  nomModele?: string
  typeModele?: string
  variableCible?: string
  mse?: number
  r2?: number
  dateEntrainement?: Date
  modeleBinaire?: Uint8Array

  constructor(data?: Partial<IModelesRegressionFacebook>) {
    super()
    this.id = data?.id
    this.nomModele = data?.nomModele
    this.typeModele = data?.typeModele
    this.variableCible = data?.variableCible
    this.mse = data?.mse
    this.r2 = data?.r2
    this.dateEntrainement = data?.dateEntrainement
    this.modeleBinaire = data?.modeleBinaire
  }

  static override getKey(): string {
    return 'id'
  }

  public override getKeyValue(): string {
    return String(this.id)
  }

  static override getReferenceKey(): string {
    return 'nomModele'
  }

  public override getReferenceValue(): string {
    return String(this.nomModele)
  }

  protected static override searchDaoMetadata: EntitySearchField[] = [
    {
      key: 'id',
      label: 'Id',
      type: 'string',
      sortable: true,
      showInTable: true,
      showInFilter: true,
      identifier: true,
    },

    {
      key: 'nomModele',
      label: 'Nom modele',
      type: 'text',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'typeModele',
      label: 'Type modele',
      type: 'text',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'variableCible',
      label: 'Variable cible',
      type: 'text',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'mse',
      label: 'Mse',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'mseMin',
      label: 'Mse Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'mseMax',
      label: 'Mse Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'r2',
      label: 'R2',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'r2Min',
      label: 'R2 Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'r2Max',
      label: 'R2 Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'dateEntrainement',
      label: 'Date entrainement',
      type: 'datetime-local',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'modeleBinaire',
      label: 'Modele binaire',
      type: 'file',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
  ]
}

export class ModelesRegressionFacebookFormDTO {
  id?: number
  nomModele?: string
  typeModele?: string
  variableCible?: string
  mse?: number
  r2?: number
  dateEntrainement?: Date
  modeleBinaire?: Uint8Array

  constructor(data?: Partial<ModelesRegressionFacebookFormDTO>) {
    this.id = data?.id
    this.nomModele = data?.nomModele
    this.typeModele = data?.typeModele
    this.variableCible = data?.variableCible
    this.mse = data?.mse
    this.r2 = data?.r2
    this.dateEntrainement = data?.dateEntrainement
    this.modeleBinaire = data?.modeleBinaire
  }

  static parse(data?: Partial<IModelesRegressionFacebook> | IModelesRegressionFacebook | null) {
    const instance = new ModelesRegressionFacebookFormDTO()
    instance.id = data?.id
    instance.nomModele = data?.nomModele
    instance.typeModele = data?.typeModele
    instance.variableCible = data?.variableCible
    instance.mse = data?.mse
    instance.r2 = data?.r2
    instance.dateEntrainement = data?.dateEntrainement
    instance.modeleBinaire = data?.modeleBinaire
    return instance
  }

  static parseList(data?: ModelesRegressionFacebook[] | null): ModelesRegressionFacebookFormDTO[] {
    if (!data || data.length === 0) return []
    return data.map((item) => ModelesRegressionFacebookFormDTO.parse(item))
  }

  async toEntity(): Promise<Partial<ModelesRegressionFacebook>> {
    const entity: Partial<ModelesRegressionFacebook> = new ModelesRegressionFacebook({
      id: this.id,

      nomModele: this.nomModele,

      typeModele: this.typeModele,

      variableCible: this.variableCible,

      mse: this.mse,

      r2: this.r2,

      dateEntrainement: this.dateEntrainement,

      modeleBinaire: this.modeleBinaire,
    })

    return entity
  }

  static async toEntities(data?: ModelesRegressionFacebookFormDTO[] | null) {
    const entities: Promise<Partial<ModelesRegressionFacebook>>[] = []
    data?.forEach(async (item) => {
      entities.push(item.toEntity())
    })
    return Promise.all(entities)
  }
}
