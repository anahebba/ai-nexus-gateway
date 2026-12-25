import { useSyncExternalStore } from 'react'

const listen = (onChange) => {
  window.addEventListener('hashchange', onChange)
  return () => window.removeEventListener('hashchange', onChange)
}

// The page is in the address, like #/prompts/salary-app. So F5 and the back button work
export function usePage() {
  const hash = useSyncExternalStore(listen, () => window.location.hash)
  const [page = '', appName = ''] = hash.replace(/^#\/?/, '').split('/').map(decodeURIComponent)
  return { page: page || 'overview', appName }
}

export const address = (page, appName) => `#/${page}${appName ? `/${encodeURIComponent(appName)}` : ''}`
