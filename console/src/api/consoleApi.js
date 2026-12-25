import axios from 'axios'

const api = axios.create({ baseURL: '/v1/console' })
const read = async (address) => (await api.get(address)).data
const app = (appName) => `/apps/${encodeURIComponent(appName)}`

// Login
export async function whoAmI() {
  try {
    return await read('/me')
  } catch (error) {
    if (error.response?.status === 401) return null
    throw error
  }
}
export const logIn = (email, password) => api.post('/login', new URLSearchParams({ email, password }))
export const logOut = () => api.post('/logout')
export const changePassword = (currentPassword, newPassword) =>
  api.post('/me/password', { currentPassword, newPassword })

// One app
export const myApps = () => read('/apps')
export const appOverview = (appName) => read(`${app(appName)}/overview`)
export const appUsage = (appName) => read(`${app(appName)}/usage`)
export const appPrompts = (appName) => read(`${app(appName)}/prompts`)
export const switchPrompt = (appName, useCase, version) =>
  api.post(`${app(appName)}/switch-prompt`, { useCase, version })
export const changeBudget = (appName, oldBudgetUsd, newBudgetUsd) =>
  api.post(`${app(appName)}/change-budget`, { oldBudgetUsd, newBudgetUsd })

export const addPrompt = (appName, prompt) => api.post(`${app(appName)}/prompts`, prompt)

// Registering apps, only for admins
export const allApps = () => read('/all-apps')
export const allModels = () => read('/models')
export const registerApp = async (name, budgetUsd) => (await api.post('/apps', { name, budgetUsd })).data.key
export const replaceKey = async (appName) => (await api.post(`${app(appName)}/replace-key`)).data.key
export const addAiJob = (appName, job) => api.post(`${app(appName)}/ai-jobs`, job)
export const changeBackup = (appName, backup) => api.post(`${app(appName)}/change-backup`, backup)

// Admins change people, auditors only look
export const everybody = () => read('/people')
export const addPerson = (person) => api.post('/people/add', person)
export const giveApp = (email, application) => api.post('/people/give-app', { email, application })
export const takeApp = (email, application) => api.post('/people/take-app', { email, application })
export const switchPersonOff = (email) => api.post('/people/switch-off', { email })
export const switchPersonOn = (email) => api.post('/people/switch-on', { email })
export const latestActivity = () => read('/activity')
export const securityReport = () => read('/security')

// Nobody is logged in any more, so the next person must not see the old numbers
export function forgetPerson(queryClient) {
  queryClient.setQueryData(['me'], null)
  queryClient.removeQueries({ predicate: (query) => query.queryKey[0] !== 'me' })
}
