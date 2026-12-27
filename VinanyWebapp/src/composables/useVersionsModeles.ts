import { computed, onMounted, reactive, ref } from 'vue'
import { VersionModeleService } from '@/services/VersionModeleService'
import { CIBLES_MODELE, type CibleModele, type VersionModele } from '@/models/VersionModele'

/** Versions disponibles et choix par cible. Un choix nul suit toujours le dernier modèle. */
export function useVersionsModeles() {
  const versions = ref<VersionModele[]>([])
  const enChargement = ref(false)
  const echec = ref(false)
  const choix = reactive<Record<CibleModele, number | null>>({
    reactions_classe: null,
    commentaires_classe: null,
    vues_classe: null,
  })

  const parCible = computed(
    () =>
      Object.fromEntries(
        CIBLES_MODELE.map((c) => [c, versions.value.filter((v) => v.cible === c)]),
      ) as Record<CibleModele, VersionModele[]>,
  )

  /** Relit la liste. Un choix qui a disparu revient au dernier modèle. */
  async function charger() {
    enChargement.value = true
    echec.value = false
    try {
      versions.value = await VersionModeleService.lister()
      for (const cible of CIBLES_MODELE) {
        if (!parCible.value[cible].some((v) => v.id === choix[cible])) choix[cible] = null
      }
    } catch {
      echec.value = true
    } finally {
      enChargement.value = false
    }
  }

  /** Seuls les choix explicites partent avec la demande. */
  function modelesParCible(): Record<string, number> {
    const retenus: Record<string, number> = {}
    for (const cible of CIBLES_MODELE) {
      const id = choix[cible]
      if (id !== null) retenus[cible] = id
    }
    return retenus
  }

  onMounted(charger)

  return { versions, parCible, choix, enChargement, echec, charger, modelesParCible }
}
