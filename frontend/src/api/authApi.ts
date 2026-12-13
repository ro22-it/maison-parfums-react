import { apiRequest } from './httpClient'

export interface AuthUser {
  id: number
  email: string
  displayName: string
  role: 'CUSTOMER' | 'MANAGER' | 'ADMIN'
  token: string
}

export interface AuthCredentials {
  email: string
  password: string
}

export async function register(credentials: AuthCredentials & { displayName: string }) {
  const result = await apiRequest<AuthUser>('/api/v1/auth/register', { method: 'POST', body: JSON.stringify(credentials) })
  localStorage.setItem('mp_access_token', result.token)
  return result
}

export async function login(credentials: AuthCredentials) {
  const result = await apiRequest<AuthUser>('/api/v1/auth/login', { method: 'POST', body: JSON.stringify(credentials) })
  localStorage.setItem('mp_access_token', result.token)
  return result
}

export function logout() {
  localStorage.removeItem('mp_access_token')
}

export function isAuthenticated() {
  return Boolean(localStorage.getItem('mp_access_token'))
}
