import { ref, reactive, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useVersionsModeles } from '@/composables/useVersionsModeles'
import { codeErreur, messageErreur } from '@/services/http'
import { SimulationService } from '@/services/SimulationService'
import type { SimulationRequest, SimulationResultat } from '@/models/SimulationModel'
import { libelleClasse } from '@/utils/classes'

export function useSimulation() {
  const { t } = useI18n()
  const isLoading = ref<boolean>(false)
  const resultat = ref<SimulationResultat | null>(null)
  const erreur = ref<string | null>(null)
  const versions = useVersionsModeles()

  // Texte saisi pour détection automatique (optionnel)
  const texteMessage = ref<string>(
    'Découvrez notre nouvelle collection exclusive ! 🚀 Avez-vous déjà testé ? Dites-le nous en commentaire ! #Tendance #Nouveauté',
  )

  // Formulaire de simulation
  const form = reactive<SimulationRequest>({
    typePost: 'photo',
    longueurMessage: 120,
    nbHashtags: 2,
    nbTags: 0,
    contientLienExterne: false,
    contientEmoji: true,
    contientQuestion: true,
    ratioImage: '1:1',
    nbPhotosAlbum: 2,
    dureeVideo: 30,
    longueurTitreVideo: 15,
    jourSemaine: 'jeudi',
    heurePublication: 18,
    joursDepuisDernierPost: 1,
    nbPosts7j: 3,
    nbPosts30j: 12,
  })

  // Synchronisation automatique depuis le texte si activé
  function analyserTexte() {
    const txt = texteMessage.value || ''
    form.longueurMessage = txt.length

    // Hashtags
    const hashtags = txt.match(/#\w+/g)
    form.nbHashtags = hashtags ? hashtags.length : 0

    // Question
    form.contientQuestion = txt.includes('?')

    // Emoji
    const emojiRegex = /[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}\u{1F1E6}-\u{1F1FF}]/u
    form.contientEmoji = emojiRegex.test(txt)

    // Lien externe
    const urlRegex = /(https?:\/\/[^\s]+)/g
    form.contientLienExterne = urlRegex.test(txt)
  }

  // Surveiller les changements du texte
  watch(texteMessage, () => {
    analyserTexte()
  })

  // Lancer la prédiction
  async function predire() {
    isLoading.value = true
    erreur.value = null
    resultat.value = null

    try {
      const res = await SimulationService.predire({
        ...form,
        modelesParCible: versions.modelesParCible(),
      })
      resultat.value = res
      if (res.erreur) {
        erreur.value = res.erreur
      }
    } catch (err) {
      if ((await codeErreur(err)) === 'MODELE_INTROUVABLE') {
        await versions.charger()
        erreur.value = t('versions.disparue')
      } else {
        erreur.value = messageErreur(err, t('simulation.echec'))
      }
    } finally {
      isLoading.value = false
    }
  }

  // Préréglages types
  function appliquerPreset(type: 'photo' | 'video' | 'album' | 'lien') {
    switch (type) {
      case 'photo':
        form.typePost = 'photo'
        form.ratioImage = '1:1'
        texteMessage.value = 'Nouveau coup de cœur du jour ! ❤️ Qu’en pensez-vous ? #Design #Style'
        form.jourSemaine = 'vendredi'
        form.heurePublication = 18
        break
      case 'video':
        form.typePost = 'video'
        form.dureeVideo = 45
        form.longueurTitreVideo = 25
        texteMessage.value =
          'Tutoriel complet en 45 secondes pour booster vos résultats ! 🎬 Regardez jusqu’au bout ! #Tuto'
        form.jourSemaine = 'mercredi'
        form.heurePublication = 19
        break
      case 'album':
        form.typePost = 'album'
        form.nbPhotosAlbum = 4
        texteMessage.value =
          'Retour en images sur notre événement de ce week-end ! 📸 Merci à tous les participants !'
        form.jourSemaine = 'samedi'
        form.heurePublication = 14
        break
      case 'lien':
        form.typePost = 'lien'
        texteMessage.value =
          'Notre dernier article de blog est enfin en ligne : https://example.com/article ! Bonne lecture à tous 📖'
        form.contientLienExterne = true
        form.jourSemaine = 'lundi'
        form.heurePublication = 9
        break
    }
    analyserTexte()
  }

  function formatClasseLabel(cible: string, classe: string): string {
    if (!classe || classe === 'inconnue') return 'Non déterminée'
    if (classe === 'non_applicable') return 'Non applicable'

    if (cible === 'reactions_classe') {
      return libelleClasse(classe)
    }
    if (cible === 'commentaires_classe') {
      if (classe === '0') return libelleClasse('faible')
      if (classe === '1+') return libelleClasse('eleve')
      return libelleClasse(classe)
    }
    if (cible === 'vues_classe') {
      return libelleClasse(classe)
    }
    return classe
  }

  return {
    versions,
    isLoading,
    resultat,
    erreur,
    texteMessage,
    form,
    predire,
    appliquerPreset,
    analyserTexte,
    formatClasseLabel,
  }
}
