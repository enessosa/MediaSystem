import { apiFetch } from './client'
import type { User } from './users'

export interface Login {
  identifier: string
  password: string
}

/** Antwort auf den Login. Wer eingeloggt ist, fragt das Frontend danach über getCurrentUser ab. */
export interface AuthenticatedSession {
  name: string
  authorities: { authority: string }[]
}

export interface Registration {
  username: string
  password: string
  codeword: string | null
}

export function login(credentials: Login): Promise<AuthenticatedSession> {
  return apiFetch<AuthenticatedSession>('/auth/login', {
    method: 'POST',
    body: JSON.stringify(credentials),
  })
}

export function register(registration: Registration): Promise<User> {
  return apiFetch<User>('/auth/register', {
    method: 'POST',
    body: JSON.stringify(registration),
  })
}

export function logout(): Promise<void> {
  return apiFetch<void>('/logout', { method: 'POST', redirect: 'manual' })
}
