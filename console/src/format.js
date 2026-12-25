export const number = (value) => value.toLocaleString('en-US')
export const seconds = (millis) => `${(millis / 1000).toFixed(1)} s`
export const time = (value) => new Date(value).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' })
export const orDash = (value, format = String) => (value == null ? '–' : format(value))

// AI calls cost very little, so small amounts need more digits
export function money(value) {
  const amount = Number(value)
  if (amount === 0) return '$0'
  const hasWholeCents = Number(amount.toFixed(2)) === amount
  return `$${amount.toFixed(amount < 1 && !hasWholeCents ? 4 : 2)}`
}

const providerNames = { ANTHROPIC: 'Claude', OLLAMA: 'Ollama' }
export const providerName = (provider) => providerNames[provider] ?? provider

export const errorText = (error) => error.response?.data?.message ?? 'Nexus does not answer. Please try again'
