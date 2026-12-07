export type Tone =
  | 'primary'
  | 'secondary'
  | 'accent'
  | 'error'
  | 'success'
  | 'warning'
  | 'info'
  | 'neutral'

/** Fond léger + texte coloré (pastille d'icône) */
export const toneSoftClass: Record<Tone, string> = {
  primary: 'bg-primary/10 text-primary',
  secondary: 'bg-secondary/10 text-secondary',
  accent: 'bg-accent/10 text-accent',
  error: 'bg-error/10 text-error',
  success: 'bg-success/10 text-success',
  warning: 'bg-warning/10 text-warning',
  info: 'bg-info/10 text-info',
  neutral: 'bg-neutral/10 text-neutral',
}

export const toneTextClass: Record<Tone, string> = {
  primary: 'text-primary',
  secondary: 'text-secondary',
  accent: 'text-accent',
  error: 'text-error',
  success: 'text-success',
  warning: 'text-warning',
  info: 'text-info',
  neutral: 'text-neutral',
}

export const toneProgressClass: Record<Tone, string> = {
  primary: 'progress-primary',
  secondary: 'progress-secondary',
  accent: 'progress-accent',
  error: 'progress-error',
  success: 'progress-success',
  warning: 'progress-warning',
  info: 'progress-info',
  neutral: 'progress-neutral',
}

export const toneBadgeClass: Record<Tone | 'ghost', string> = {
  primary: 'badge-primary',
  secondary: 'badge-secondary',
  accent: 'badge-accent',
  error: 'badge-error text-white',
  success: 'badge-success text-white',
  warning: 'badge-warning text-warning-content',
  info: 'badge-info text-info-content',
  neutral: 'badge-neutral',
  ghost: 'badge-ghost',
}
