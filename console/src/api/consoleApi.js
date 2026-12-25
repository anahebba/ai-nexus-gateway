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