import { BaseModel } from './BaseModel'
import { type EntitySearchField } from './EntityModel'

export interface IDonneesFacebookBrute {
  id?: number
  longueurMessage?: number
  nbHashtags?: number
  nbTags?: number
  contientLienExterne?: boolean
  contientEmoji?: boolean
  contientQuestion?: boolean
  typePost?: string
  ratioImage?: string
  nbPhotosAlbum?: number
  dureeVideo?: number
  longueurTitreVideo?: number
  jourSemaine?: string
  heurePublication?: number
  joursDepuisDernierPost?: number
  nbPosts7j?: number
  nbPosts30j?: number
  vues?: number
  reactions?: number
  commentaires?: number
  dateInsertion?: Date
  message?: string | null
  reel?: boolean | null
  vuesSponsorisees?: number | null
}

export class DonneesFacebookBrute extends BaseModel implements IDonneesFacebookBrute {
  id?: number
  longueurMessage?: number
  nbHashtags?: number
  nbTags?: number
  contientLienExterne?: boolean
  contientEmoji?: boolean
  contientQuestion?: boolean
  typePost?: string
  ratioImage?: string
  nbPhotosAlbum?: number
  dureeVideo?: number
  longueurTitreVideo?: number
  jourSemaine?: string
  heurePublication?: number
  joursDepuisDernierPost?: number
  nbPosts7j?: number
  nbPosts30j?: number
  vues?: number
  reactions?: number
  commentaires?: number
  dateInsertion?: Date
  message?: string | null
  reel?: boolean | null
  vuesSponsorisees?: number | null

  constructor(data?: Partial<IDonneesFacebookBrute>) {
    super()
    this.id = data?.id
    this.longueurMessage = data?.longueurMessage
    this.nbHashtags = data?.nbHashtags
    this.nbTags = data?.nbTags
    this.contientLienExterne = data?.contientLienExterne
    this.contientEmoji = data?.contientEmoji
    this.contientQuestion = data?.contientQuestion
    this.typePost = data?.typePost
    this.ratioImage = data?.ratioImage
    this.nbPhotosAlbum = data?.nbPhotosAlbum
    this.dureeVideo = data?.dureeVideo
    this.longueurTitreVideo = data?.longueurTitreVideo
    this.jourSemaine = data?.jourSemaine
    this.heurePublication = data?.heurePublication
    this.joursDepuisDernierPost = data?.joursDepuisDernierPost
    this.nbPosts7j = data?.nbPosts7j
    this.nbPosts30j = data?.nbPosts30j
    this.vues = data?.vues
    this.reactions = data?.reactions
    this.commentaires = data?.commentaires
    this.dateInsertion = data?.dateInsertion
    this.message = data?.message
    this.reel = data?.reel
    this.vuesSponsorisees = data?.vuesSponsorisees
  }

  static override getKey(): string {
    return 'id'
  }

  public override getKeyValue(): string {
    return String(this.id)
  }

  static override getReferenceKey(): string {
    return 'longueurMessage'
  }

  public override getReferenceValue(): string {
    return String(this.longueurMessage)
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
      key: 'longueurMessage',
      label: 'Longueur message',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'longueurMessageMin',
      label: 'Longueur message Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'longueurMessageMax',
      label: 'Longueur message Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'nbHashtags',
      label: 'Nb hashtags',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'nbHashtagsMin',
      label: 'Nb hashtags Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'nbHashtagsMax',
      label: 'Nb hashtags Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'nbTags',
      label: 'Nb tags',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'nbTagsMin',
      label: 'Nb tags Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'nbTagsMax',
      label: 'Nb tags Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'contientLienExterne',
      label: 'Contient lien externe',
      type: 'checkbox',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'contientEmoji',
      label: 'Contient emoji',
      type: 'checkbox',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'contientQuestion',
      label: 'Contient question',
      type: 'checkbox',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'typePost',
      label: 'Type post',
      type: 'text',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'ratioImage',
      label: 'Ratio image',
      type: 'text',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'nbPhotosAlbum',
      label: 'Nb photos album',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'nbPhotosAlbumMin',
      label: 'Nb photos album Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'nbPhotosAlbumMax',
      label: 'Nb photos album Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'dureeVideo',
      label: 'Duree video',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'dureeVideoMin',
      label: 'Duree video Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'dureeVideoMax',
      label: 'Duree video Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'longueurTitreVideo',
      label: 'Longueur titre video',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'longueurTitreVideoMin',
      label: 'Longueur titre video Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'longueurTitreVideoMax',
      label: 'Longueur titre video Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'jourSemaine',
      label: 'Jour semaine',
      type: 'text',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'heurePublication',
      label: 'Heure publication',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'heurePublicationMin',
      label: 'Heure publication Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'heurePublicationMax',
      label: 'Heure publication Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'joursDepuisDernierPost',
      label: 'Jours depuis dernier post',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'joursDepuisDernierPostMin',
      label: 'Jours depuis dernier post Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'joursDepuisDernierPostMax',
      label: 'Jours depuis dernier post Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'nbPosts7j',
      label: 'Nb posts7j',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'nbPosts7jMin',
      label: 'Nb posts7j Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'nbPosts7jMax',
      label: 'Nb posts7j Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'nbPosts30j',
      label: 'Nb posts30j',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'nbPosts30jMin',
      label: 'Nb posts30j Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'nbPosts30jMax',
      label: 'Nb posts30j Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'vues',
      label: 'Vues',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'vuesMin',
      label: 'Vues Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'vuesMax',
      label: 'Vues Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'reactions',
      label: 'Reactions',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'reactionsMin',
      label: 'Reactions Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'reactionsMax',
      label: 'Reactions Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'commentaires',
      label: 'Commentaires',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'commentairesMin',
      label: 'Commentaires Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'commentairesMax',
      label: 'Commentaires Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'dateInsertion',
      label: 'Date insertion',
      type: 'datetime-local',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
  ]
}

export class DonneesFacebookBruteFormDTO {
  id?: number
  longueurMessage?: number
  nbHashtags?: number
  nbTags?: number
  contientLienExterne?: boolean
  contientEmoji?: boolean
  contientQuestion?: boolean
  typePost?: string
  ratioImage?: string
  nbPhotosAlbum?: number
  dureeVideo?: number
  longueurTitreVideo?: number
  jourSemaine?: string
  heurePublication?: number
  joursDepuisDernierPost?: number
  nbPosts7j?: number
  nbPosts30j?: number
  vues?: number
  reactions?: number
  commentaires?: number
  dateInsertion?: Date

  constructor(data?: Partial<DonneesFacebookBruteFormDTO>) {
    this.id = data?.id
    this.longueurMessage = data?.longueurMessage
    this.nbHashtags = data?.nbHashtags
    this.nbTags = data?.nbTags
    this.contientLienExterne = data?.contientLienExterne
    this.contientEmoji = data?.contientEmoji
    this.contientQuestion = data?.contientQuestion
    this.typePost = data?.typePost
    this.ratioImage = data?.ratioImage
    this.nbPhotosAlbum = data?.nbPhotosAlbum
    this.dureeVideo = data?.dureeVideo
    this.longueurTitreVideo = data?.longueurTitreVideo
    this.jourSemaine = data?.jourSemaine
    this.heurePublication = data?.heurePublication
    this.joursDepuisDernierPost = data?.joursDepuisDernierPost
    this.nbPosts7j = data?.nbPosts7j
    this.nbPosts30j = data?.nbPosts30j
    this.vues = data?.vues
    this.reactions = data?.reactions
    this.commentaires = data?.commentaires
    this.dateInsertion = data?.dateInsertion
  }

  static parse(data?: Partial<IDonneesFacebookBrute> | IDonneesFacebookBrute | null) {
    const instance = new DonneesFacebookBruteFormDTO()
    instance.id = data?.id
    instance.longueurMessage = data?.longueurMessage
    instance.nbHashtags = data?.nbHashtags
    instance.nbTags = data?.nbTags
    instance.contientLienExterne = data?.contientLienExterne
    instance.contientEmoji = data?.contientEmoji
    instance.contientQuestion = data?.contientQuestion
    instance.typePost = data?.typePost
    instance.ratioImage = data?.ratioImage
    instance.nbPhotosAlbum = data?.nbPhotosAlbum
    instance.dureeVideo = data?.dureeVideo
    instance.longueurTitreVideo = data?.longueurTitreVideo
    instance.jourSemaine = data?.jourSemaine
    instance.heurePublication = data?.heurePublication
    instance.joursDepuisDernierPost = data?.joursDepuisDernierPost
    instance.nbPosts7j = data?.nbPosts7j
    instance.nbPosts30j = data?.nbPosts30j
    instance.vues = data?.vues
    instance.reactions = data?.reactions
    instance.commentaires = data?.commentaires
    instance.dateInsertion = data?.dateInsertion
    return instance
  }

  static parseList(data?: DonneesFacebookBrute[] | null): DonneesFacebookBruteFormDTO[] {
    if (!data || data.length === 0) return []
    return data.map((item) => DonneesFacebookBruteFormDTO.parse(item))
  }

  async toEntity(): Promise<Partial<DonneesFacebookBrute>> {
    const entity: Partial<DonneesFacebookBrute> = new DonneesFacebookBrute({
      id: this.id,

      longueurMessage: this.longueurMessage,

      nbHashtags: this.nbHashtags,

      nbTags: this.nbTags,

      contientLienExterne: this.contientLienExterne,

      contientEmoji: this.contientEmoji,

      contientQuestion: this.contientQuestion,

      typePost: this.typePost,

      ratioImage: this.ratioImage,

      nbPhotosAlbum: this.nbPhotosAlbum,

      dureeVideo: this.dureeVideo,

      longueurTitreVideo: this.longueurTitreVideo,

      jourSemaine: this.jourSemaine,

      heurePublication: this.heurePublication,

      joursDepuisDernierPost: this.joursDepuisDernierPost,

      nbPosts7j: this.nbPosts7j,

      nbPosts30j: this.nbPosts30j,

      vues: this.vues,

      reactions: this.reactions,

      commentaires: this.commentaires,

      dateInsertion: this.dateInsertion,
    })

    return entity
  }

  static async toEntities(data?: DonneesFacebookBruteFormDTO[] | null) {
    const entities: Promise<Partial<DonneesFacebookBrute>>[] = []
    data?.forEach(async (item) => {
      entities.push(item.toEntity())
    })
    return Promise.all(entities)
  }
}
