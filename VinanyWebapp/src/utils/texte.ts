import type { SimulationRequest } from '@/models/SimulationModel'

/** Met à jour les mesures du formulaire d'après le texte saisi. */
export function analyserTexte(form: SimulationRequest, texte: string) {
  form.longueurMessage = texte.length

  // Hashtags
  const hashtags = texte.match(/#\w+/g)
  form.nbHashtags = hashtags ? hashtags.length : 0

  // Question
  form.contientQuestion = texte.includes('?')

  // Emoji
  const emojiRegex = /[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}\u{1F1E6}-\u{1F1FF}]/u
  form.contientEmoji = emojiRegex.test(texte)

  // Lien externe
  const urlRegex = /(https?:\/\/[^\s]+)/g
  form.contientLienExterne = urlRegex.test(texte)
}

/**
 * Brouillon à envoyer, avec son texte. Un champ vide alors que le formulaire annonce une longueur
 * signifie « texte non saisi », pas « publication sans texte ».
 */
export function avecTexte(form: SimulationRequest, texte: string): SimulationRequest {
  const message = texte || form.longueurMessage === 0 ? texte : undefined
  return { ...form, message, reel: form.typePost === 'video' && !!form.reel }
}
