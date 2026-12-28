import { BaseModel } from './BaseModel'
import { type EntitySearchField } from './EntityModel'

export interface IDonneesFacebookEncoded {
  id?: number
  longueurMessage?: number
  nbHashtags?: number
  nbTags?: number
  contientLienExterne?: number
  contientEmoji?: number
  contientQuestion?: number
  typePostPhoto?: number
  typePostAlbum?: number
  typePostVideo?: number
  typePostLien?: number
  typePostEvenement?: number
  ratioImage?: number
  nbPhotosAlbum?: number
  dureeVideo?: number
  longueurTitreVideo?: number
  jourLundi?: number
  jourMardi?: number
  jourMercredi?: number
  jourJeudi?: number
  jourVendredi?: number
  jourSamedi?: number
  heurePublication?: number
  joursDepuisDernierPost?: number
  nbPosts7j?: number
  nbPosts30j?: number
  vues?: number
  reactions?: number
  commentaires?: number
  reactionsClasse?: string
  commentairesClasse?: string
  vuesClasse?: string
  dateInsertion?: Date
  reel?: number | null
  sansTexte?: number | null
  nbEmojis?: number | null
  nbSautsLigne?: number | null
  nbExclamations?: number | null
  partMajuscules?: number | null
  nbChiffres?: number | null
  sponsorisee?: number | null
}

export class DonneesFacebookEncoded extends BaseModel implements IDonneesFacebookEncoded {
  id?: number
  longueurMessage?: number
  nbHashtags?: number
  nbTags?: number
  contientLienExterne?: number
  contientEmoji?: number
  contientQuestion?: number
  typePostPhoto?: number
  typePostAlbum?: number
  typePostVideo?: number
  typePostLien?: number
  typePostEvenement?: number
  ratioImage?: number
  nbPhotosAlbum?: number
  dureeVideo?: number
  longueurTitreVideo?: number
  jourLundi?: number
  jourMardi?: number
  jourMercredi?: number
  jourJeudi?: number
  jourVendredi?: number
  jourSamedi?: number
  heurePublication?: number
  joursDepuisDernierPost?: number
  nbPosts7j?: number
  nbPosts30j?: number
  vues?: number
  reactions?: number
  commentaires?: number
  reactionsClasse?: string
  commentairesClasse?: string
  vuesClasse?: string
  dateInsertion?: Date
  reel?: number | null
  sansTexte?: number | null
  nbEmojis?: number | null
  nbSautsLigne?: number | null
  nbExclamations?: number | null
  partMajuscules?: number | null
  nbChiffres?: number | null
  sponsorisee?: number | null

  constructor(data?: Partial<IDonneesFacebookEncoded>) {
    super()
    this.id = data?.id
    this.longueurMessage = data?.longueurMessage
    this.nbHashtags = data?.nbHashtags
    this.nbTags = data?.nbTags
    this.contientLienExterne = data?.contientLienExterne
    this.contientEmoji = data?.contientEmoji
    this.contientQuestion = data?.contientQuestion
    this.typePostPhoto = data?.typePostPhoto
    this.typePostAlbum = data?.typePostAlbum
    this.typePostVideo = data?.typePostVideo
    this.typePostLien = data?.typePostLien
    this.typePostEvenement = data?.typePostEvenement
    this.ratioImage = data?.ratioImage
    this.nbPhotosAlbum = data?.nbPhotosAlbum
    this.dureeVideo = data?.dureeVideo
    this.longueurTitreVideo = data?.longueurTitreVideo
    this.jourLundi = data?.jourLundi
    this.jourMardi = data?.jourMardi
    this.jourMercredi = data?.jourMercredi
    this.jourJeudi = data?.jourJeudi
    this.jourVendredi = data?.jourVendredi
    this.jourSamedi = data?.jourSamedi
    this.heurePublication = data?.heurePublication
    this.joursDepuisDernierPost = data?.joursDepuisDernierPost
    this.nbPosts7j = data?.nbPosts7j
    this.nbPosts30j = data?.nbPosts30j
    this.vues = data?.vues
    this.reactions = data?.reactions
    this.commentaires = data?.commentaires
    this.reactionsClasse = data?.reactionsClasse
    this.commentairesClasse = data?.commentairesClasse
    this.vuesClasse = data?.vuesClasse
    this.dateInsertion = data?.dateInsertion
    this.reel = data?.reel
    this.sansTexte = data?.sansTexte
    this.nbEmojis = data?.nbEmojis
    this.nbSautsLigne = data?.nbSautsLigne
    this.nbExclamations = data?.nbExclamations
    this.partMajuscules = data?.partMajuscules
    this.nbChiffres = data?.nbChiffres
    this.sponsorisee = data?.sponsorisee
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
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'contientLienExterneMin',
      label: 'Contient lien externe Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'contientLienExterneMax',
      label: 'Contient lien externe Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'contientEmoji',
      label: 'Contient emoji',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'contientEmojiMin',
      label: 'Contient emoji Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'contientEmojiMax',
      label: 'Contient emoji Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'contientQuestion',
      label: 'Contient question',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'contientQuestionMin',
      label: 'Contient question Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'contientQuestionMax',
      label: 'Contient question Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'typePostPhoto',
      label: 'Type post photo',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'typePostPhotoMin',
      label: 'Type post photo Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'typePostPhotoMax',
      label: 'Type post photo Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'typePostAlbum',
      label: 'Type post album',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'typePostAlbumMin',
      label: 'Type post album Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'typePostAlbumMax',
      label: 'Type post album Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'typePostVideo',
      label: 'Type post video',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'typePostVideoMin',
      label: 'Type post video Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'typePostVideoMax',
      label: 'Type post video Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'typePostLien',
      label: 'Type post lien',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'typePostLienMin',
      label: 'Type post lien Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'typePostLienMax',
      label: 'Type post lien Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'typePostEvenement',
      label: 'Type post evenement',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'typePostEvenementMin',
      label: 'Type post evenement Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'typePostEvenementMax',
      label: 'Type post evenement Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'ratioImage',
      label: 'Ratio image',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'ratioImageMin',
      label: 'Ratio image Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'ratioImageMax',
      label: 'Ratio image Max',
      type: 'number',
      sortable: false,
      showInTable: false,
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
      key: 'jourLundi',
      label: 'Jour lundi',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'jourLundiMin',
      label: 'Jour lundi Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'jourLundiMax',
      label: 'Jour lundi Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'jourMardi',
      label: 'Jour mardi',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'jourMardiMin',
      label: 'Jour mardi Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'jourMardiMax',
      label: 'Jour mardi Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'jourMercredi',
      label: 'Jour mercredi',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'jourMercrediMin',
      label: 'Jour mercredi Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'jourMercrediMax',
      label: 'Jour mercredi Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'jourJeudi',
      label: 'Jour jeudi',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'jourJeudiMin',
      label: 'Jour jeudi Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'jourJeudiMax',
      label: 'Jour jeudi Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'jourVendredi',
      label: 'Jour vendredi',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'jourVendrediMin',
      label: 'Jour vendredi Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'jourVendrediMax',
      label: 'Jour vendredi Max',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },

    {
      key: 'jourSamedi',
      label: 'Jour samedi',
      type: 'number',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'jourSamediMin',
      label: 'Jour samedi Min',
      type: 'number',
      sortable: false,
      showInTable: false,
      showInFilter: true,
    },
    {
      key: 'jourSamediMax',
      label: 'Jour samedi Max',
      type: 'number',
      sortable: false,
      showInTable: false,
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
      key: 'reactionsClasse',
      label: 'Réactions (classe)',
      type: 'text',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'commentairesClasse',
      label: 'Commentaires (classe)',
      type: 'text',
      sortable: true,
      showInTable: true,
      showInFilter: true,
    },
    {
      key: 'vuesClasse',
      label: 'Vues (classe)',
      type: 'text',
      sortable: true,
      showInTable: true,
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

export class DonneesFacebookEncodedFormDTO {
  id?: number
  longueurMessage?: number
  nbHashtags?: number
  nbTags?: number
  contientLienExterne?: number
  contientEmoji?: number
  contientQuestion?: number
  typePostPhoto?: number
  typePostAlbum?: number
  typePostVideo?: number
  typePostLien?: number
  typePostEvenement?: number
  ratioImage?: number
  nbPhotosAlbum?: number
  dureeVideo?: number
  longueurTitreVideo?: number
  jourLundi?: number
  jourMardi?: number
  jourMercredi?: number
  jourJeudi?: number
  jourVendredi?: number
  jourSamedi?: number
  heurePublication?: number
  joursDepuisDernierPost?: number
  nbPosts7j?: number
  nbPosts30j?: number
  vues?: number
  reactions?: number
  commentaires?: number
  reactionsClasse?: string
  commentairesClasse?: string
  vuesClasse?: string
  dateInsertion?: Date

  constructor(data?: Partial<DonneesFacebookEncodedFormDTO>) {
    this.id = data?.id
    this.longueurMessage = data?.longueurMessage
    this.nbHashtags = data?.nbHashtags
    this.nbTags = data?.nbTags
    this.contientLienExterne = data?.contientLienExterne
    this.contientEmoji = data?.contientEmoji
    this.contientQuestion = data?.contientQuestion
    this.typePostPhoto = data?.typePostPhoto
    this.typePostAlbum = data?.typePostAlbum
    this.typePostVideo = data?.typePostVideo
    this.typePostLien = data?.typePostLien
    this.typePostEvenement = data?.typePostEvenement
    this.ratioImage = data?.ratioImage
    this.nbPhotosAlbum = data?.nbPhotosAlbum
    this.dureeVideo = data?.dureeVideo
    this.longueurTitreVideo = data?.longueurTitreVideo
    this.jourLundi = data?.jourLundi
    this.jourMardi = data?.jourMardi
    this.jourMercredi = data?.jourMercredi
    this.jourJeudi = data?.jourJeudi
    this.jourVendredi = data?.jourVendredi
    this.jourSamedi = data?.jourSamedi
    this.heurePublication = data?.heurePublication
    this.joursDepuisDernierPost = data?.joursDepuisDernierPost
    this.nbPosts7j = data?.nbPosts7j
    this.nbPosts30j = data?.nbPosts30j
    this.vues = data?.vues
    this.reactions = data?.reactions
    this.commentaires = data?.commentaires
    this.reactionsClasse = data?.reactionsClasse
    this.commentairesClasse = data?.commentairesClasse
    this.vuesClasse = data?.vuesClasse
    this.dateInsertion = data?.dateInsertion
  }

  static parse(data?: Partial<IDonneesFacebookEncoded> | IDonneesFacebookEncoded | null) {
    const instance = new DonneesFacebookEncodedFormDTO()
    instance.id = data?.id
    instance.longueurMessage = data?.longueurMessage
    instance.nbHashtags = data?.nbHashtags
    instance.nbTags = data?.nbTags
    instance.contientLienExterne = data?.contientLienExterne
    instance.contientEmoji = data?.contientEmoji
    instance.contientQuestion = data?.contientQuestion
    instance.typePostPhoto = data?.typePostPhoto
    instance.typePostAlbum = data?.typePostAlbum
    instance.typePostVideo = data?.typePostVideo
    instance.typePostLien = data?.typePostLien
    instance.typePostEvenement = data?.typePostEvenement
    instance.ratioImage = data?.ratioImage
    instance.nbPhotosAlbum = data?.nbPhotosAlbum
    instance.dureeVideo = data?.dureeVideo
    instance.longueurTitreVideo = data?.longueurTitreVideo
    instance.jourLundi = data?.jourLundi
    instance.jourMardi = data?.jourMardi
    instance.jourMercredi = data?.jourMercredi
    instance.jourJeudi = data?.jourJeudi
    instance.jourVendredi = data?.jourVendredi
    instance.jourSamedi = data?.jourSamedi
    instance.heurePublication = data?.heurePublication
    instance.joursDepuisDernierPost = data?.joursDepuisDernierPost
    instance.nbPosts7j = data?.nbPosts7j
    instance.nbPosts30j = data?.nbPosts30j
    instance.vues = data?.vues
    instance.reactions = data?.reactions
    instance.commentaires = data?.commentaires
    instance.reactionsClasse = data?.reactionsClasse
    instance.commentairesClasse = data?.commentairesClasse
    instance.vuesClasse = data?.vuesClasse
    instance.dateInsertion = data?.dateInsertion
    return instance
  }

  static parseList(data?: DonneesFacebookEncoded[] | null): DonneesFacebookEncodedFormDTO[] {
    if (!data || data.length === 0) return []
    return data.map((item) => DonneesFacebookEncodedFormDTO.parse(item))
  }

  async toEntity(): Promise<Partial<DonneesFacebookEncoded>> {
    const entity: Partial<DonneesFacebookEncoded> = new DonneesFacebookEncoded({
      id: this.id,

      longueurMessage: this.longueurMessage,

      nbHashtags: this.nbHashtags,

      nbTags: this.nbTags,

      contientLienExterne: this.contientLienExterne,

      contientEmoji: this.contientEmoji,

      contientQuestion: this.contientQuestion,

      typePostPhoto: this.typePostPhoto,

      typePostAlbum: this.typePostAlbum,

      typePostVideo: this.typePostVideo,

      typePostLien: this.typePostLien,

      typePostEvenement: this.typePostEvenement,

      ratioImage: this.ratioImage,

      nbPhotosAlbum: this.nbPhotosAlbum,

      dureeVideo: this.dureeVideo,

      longueurTitreVideo: this.longueurTitreVideo,

      jourLundi: this.jourLundi,

      jourMardi: this.jourMardi,

      jourMercredi: this.jourMercredi,

      jourJeudi: this.jourJeudi,

      jourVendredi: this.jourVendredi,

      jourSamedi: this.jourSamedi,

      heurePublication: this.heurePublication,

      joursDepuisDernierPost: this.joursDepuisDernierPost,

      nbPosts7j: this.nbPosts7j,

      nbPosts30j: this.nbPosts30j,

      vues: this.vues,

      reactions: this.reactions,

      commentaires: this.commentaires,

      reactionsClasse: this.reactionsClasse,

      commentairesClasse: this.commentairesClasse,

      vuesClasse: this.vuesClasse,

      dateInsertion: this.dateInsertion,
    })

    return entity
  }

  static async toEntities(data?: DonneesFacebookEncodedFormDTO[] | null) {
    const entities: Promise<Partial<DonneesFacebookEncoded>>[] = []
    data?.forEach(async (item) => {
      entities.push(item.toEntity())
    })
    return Promise.all(entities)
  }
}
