/** Date et heure courtes en français, ou la valeur reçue si elle est illisible. */
export function formatDate(iso: string): string {
  const date = new Date(iso)
  return isNaN(date.getTime())
    ? iso
    : date.toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' })
}
