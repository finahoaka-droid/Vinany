/** Date et heure locales d'un horodatage UTC envoyé sans fuseau par le serveur. */
export function formaterDateUtc(date: string): string {
  return new Date(`${date}Z`).toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' })
}
