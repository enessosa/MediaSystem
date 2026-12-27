import { apiFetch } from './client'

export interface User {
  id: number
  username: string
  admin: boolean
  createdAt: string
}

export function getCurrentUser(): Promise<User> {
  return apiFetch<User>('/users/me')
}

export function changePassword(currentPassword: string, newPassword: string): Promise<void> {
  return apiFetch<void>('/users/me/password', {
    method: 'PUT',
    body: JSON.stringify({ currentPassword, newPassword }),
  })
}

export function deleteAccount(password: string): Promise<void> {
  return apiFetch<void>('/users/me', {
    method: 'DELETE',
    body: JSON.stringify({ password }),
  })
}
