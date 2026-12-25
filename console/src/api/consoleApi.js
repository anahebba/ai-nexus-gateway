import axios from 'axios'

const api = axios.create({ baseURL: '/v1/console' })

export async function whoAmI() {
  try {
    const reply = await api.get('/me')
    return reply.data
  } catch (error) {
    if (error.response?.status === 401) return null
    throw error
  }
}

export function logIn(email, password) {
  return api.post('/login', new URLSearchParams({ email, password }))
}

export function logOut() {
  return api.post('/logout')
}

export async function myApps() {
  return (await api.get('/apps')).data
}

export async function appUsage(appName) {
  return (await api.get(`/apps/${encodeURIComponent(appName)}/usage`)).data
}

// Nobody is logged in any more, so the next person must not see the old numbers
export function forgetPerson(queryClient) {
  queryClient.setQueryData(['me'], null)
  queryClient.removeQueries({ predicate: (query) => query.queryKey[0] !== 'me' })
}
