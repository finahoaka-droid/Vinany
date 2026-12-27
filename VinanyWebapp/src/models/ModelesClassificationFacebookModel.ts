import { BaseModel } from './BaseModel'
import { type EntitySearchField } from './EntityModel'

export interface IModelesClassificationFacebook {
  id?: number
  nomModele?: string
  variableCible?: string
  accuracy?: number
  dateEntrainement?: Date
  modeleBinaire?: Uint8Array
}

export class ModelesClassificationFacebook
  extends BaseModel
  implements IModelesClassificationFacebook
{
  id?: number
  nomModele?: string
  variableCible?: string
  accuracy?: number
  dateEntrainement?: Date
  modeleBinaire?: Uint8Array

  constructor(data?: Partial<IModelesClassificationFacebook>) {
    super()
    this.id = data?.id
    this.nomModele = data?.nomModele
    this.variableCible = data?.variableCible
    this.accuracy = data?.accuracy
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
      label: 'Nom modèle',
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
      key: 'accuracy',
      label: 'Accuracy',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'accuracyMin',
      label: 'Accuracy Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'accuracyMax',
      label: 'Accuracy Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'dateEntrainement',
      label: 'Date entraînement',
      type: 'datetime-local',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'modeleBinaire',
      label: 'Modèle binaire',
      type: 'file',
      sortable: true,
      showInTable: false,
      showInFilter: true,
    },
  ]
}

export class ModelesClassificationFacebookFormDTO {
  id?: number
  nomModele?: string
  variableCible?: string
  accuracy?: number
  dateEntrainement?: Date
  modeleBinaire?: Uint8Array

  constructor(data?: Partial<ModelesClassificationFacebookFormDTO>) {
    this.id = data?.id
    this.nomModele = data?.nomModele
    this.variableCible = data?.variableCible
    this.accuracy = data?.accuracy
    this.dateEntrainement = data?.dateEntrainement
    this.modeleBinaire = data?.modeleBinaire
  }

  static parse(
    data?: Partial<IModelesClassificationFacebook> | IModelesClassificationFacebook | null,
  ) {
    const instance = new ModelesClassificationFacebookFormDTO()
    instance.id = data?.id
    instance.nomModele = data?.nomModele
    instance.variableCible = data?.variableCible
    instance.accuracy = data?.accuracy
    instance.dateEntrainement = data?.dateEntrainement
    instance.modeleBinaire = data?.modeleBinaire
    return instance
  }

  static parseList(
    data?: ModelesClassificationFacebook[] | null,
  ): ModelesClassificationFacebookFormDTO[] {
    if (!data || data.length === 0) return []
    return data.map((item) => ModelesClassificationFacebookFormDTO.parse(item))
  }

  async toEntity(): Promise<Partial<ModelesClassificationFacebook>> {
    const entity: Partial<ModelesClassificationFacebook> = new ModelesClassificationFacebook({
      id: this.id,
      nomModele: this.nomModele,
      variableCible: this.variableCible,
      accuracy: this.accuracy,
      dateEntrainement: this.dateEntrainement,
      modeleBinaire: this.modeleBinaire,
    })

    return entity
  }

  static async toEntities(data?: ModelesClassificationFacebookFormDTO[] | null) {
    const entities: Promise<Partial<ModelesClassificationFacebook>>[] = []
    data?.forEach(async (item) => {
      entities.push(item.toEntity())
    })
    return Promise.all(entities)
  }
}
