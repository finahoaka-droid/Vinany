export type Tone =
  | 'primary'
  | 'secondary'
  | 'accent'
  | 'error'
  | 'success'
  | 'warning'
  | 'info'
  | 'neutral'

/** Pastille d'icône pleine, comme sur le site d'e-Fanamby (icône blanche sur violet, etc.) */
export const toneSoftClass: Record<Tone, string> = {
  primary: 'bg-violet text-white',
  secondary: 'bg-violet-20 text-navy',
  accent: 'bg-green text-navy',
  error: 'bg-alert text-white',
  success: 'bg-green text-navy',
  warning: 'bg-warn text-navy',
  info: 'bg-violet text-white',
  neutral: 'bg-mint text-navy',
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
