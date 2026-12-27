import { useI18n } from 'vue-i18n'
import type { VersionModele } from '@/models/VersionModele'
import { formatDate } from '@/utils/dates'

/** Présentation d'une version, commune à la prédiction et aux conseils. */
export function useLibelleVersion() {
  const { t, te } = useI18n()

  function verdict(code: string | null | undefined): string {
    if (!code) return t('versions.verdictInconnu')
    return te(`simulation.reliability.${code}`) ? t(`simulation.reliability.${code}`) : code
  }

  function date(version: VersionModele): string {
    return version.date ? formatDate(version.date) : t('versions.sansDate')
  }

  /** Libellé court d'une liste déroulante : le détail s'affiche en dessous une fois la version choisie. */
  function titre(version: VersionModele): string {
    const etat = version.utilisable ? verdict(version.verdict) : t('versions.inutilisable')
    const jour = version.date
      ? new Date(version.date).toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' })
      : t('versions.sansDate')
    return `${jour} · ${etat}`
  }

  /** Une ligne : date, algorithme, volume et verdict. */
  function resume(version: VersionModele): string {
    const elements = [date(version)]
    if (version.algorithme) elements.push(version.algorithme)
    if (version.nbPublications !== null) {
      elements.push(
        t('versions.publications', { n: version.nbPublications.toLocaleString('fr-FR') }),
      )
    }
    elements.push(version.utilisable ? verdict(version.verdict) : t('versions.inutilisable'))
    return elements.join(' · ')
  }

  return { titre, resume }
}
