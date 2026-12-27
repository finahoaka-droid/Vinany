import type { PageFacebook } from '@/models/PageModel'

export function pageFictive(valeurs: Partial<PageFacebook> = {}): PageFacebook {
  return {
    id: 'page-1',
    fbPageId: '123456',
    nomOfficiel: 'Ma Page',
    alias: null,
    typeCode: 'ENREGISTREE',
    typeLibelle: 'Enregistrée',
    dateCreation: '2026-12-28T08:00:00Z',
    dateDerniereUtilisation: null,
    donneesDisponibles: true,
    supprimable: false,
    acces: {
      etatCode: 'PARTIEL',
      etatLibelle: 'Diagnostic partiel',
      dateControle: '2026-12-28T08:00:00Z',
      dateExpiration: null,
    },
    ...valeurs,
  }
}
