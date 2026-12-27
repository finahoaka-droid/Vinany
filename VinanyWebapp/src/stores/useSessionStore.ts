import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { CompteService } from '@/services/CompteService'
import { codeErreur } from '@/services/http'
import { rechargerVers } from '@/utils/navigation'
import type { Compte } from '@/models/CompteModel'

/** La session est commune aux onglets : ils se préviennent quand le compte change. */
const canal =
  typeof BroadcastChannel === 'undefined' ? null : new BroadcastChannel('vinany-session')

export const useSessionStore = defineStore('session', () => {
  const compte = ref<Compte | null>(null)
  const estChargee = ref(false)
  /** L'API ne répond pas : à distinguer d'une absence de session. */
  const serveurInjoignable = ref(false)

  const estConnecte = computed(() => compte.value !== null)

  function definir(nouveau: Compte | null) {
    compte.value = nouveau
    estChargee.value = true
    serveurInjoignable.value = false
  }

  function prevenirLesOnglets() {
    canal?.postMessage(compte.value?.id ?? null)
  }

  /** Lit la session une fois. En cas de panne, la prochaine navigation réessaie. */
  async function charger() {
    if (estChargee.value) return
    try {
      definir(await CompteService.moi())
    } catch (erreur) {
      if ((await codeErreur(erreur)) === 'SESSION_REQUISE') definir(null)
      else serveurInjoignable.value = true
    }
  }

  async function inscrire(identifiant: string, motDePasse: string) {
    definir(await CompteService.inscrire(identifiant, motDePasse))
    prevenirLesOnglets()
  }

  async function connecter(identifiant: string, motDePasse: string) {
    definir(await CompteService.connecter(identifiant, motDePasse))
    prevenirLesOnglets()
  }

  async function changerMotDePasse(ancien: string, nouveau: string) {
    definir(await CompteService.changerMotDePasse(ancien, nouveau))
  }

  async function deconnecter() {
    try {
      await CompteService.deconnecter()
    } catch (erreur) {
      // Une session déjà fermée est le résultat voulu. Sinon elle reste ouverte, il faut le dire.
      if ((await codeErreur(erreur)) !== 'SESSION_REQUISE') throw erreur
    }
    quitter()
  }

  async function supprimer(motDePasse: string) {
    await CompteService.supprimer(motDePasse)
    quitter()
  }

  function quitter() {
    definir(null)
    prevenirLesOnglets()
    rechargerVers('/')
  }

  canal?.addEventListener('message', (e: MessageEvent<string | null>) => {
    if (estChargee.value && e.data !== (compte.value?.id ?? null)) {
      rechargerVers(e.data ? '/home' : '/')
    }
  })

  return {
    compte,
    estChargee,
    estConnecte,
    serveurInjoignable,
    definir,
    charger,
    inscrire,
    connecter,
    changerMotDePasse,
    deconnecter,
    supprimer,
  }
})
