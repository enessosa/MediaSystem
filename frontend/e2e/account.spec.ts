import { expect, test, type Page } from '@playwright/test'
import { mockApi } from './mockApi'

function requestTo(page: Page, method: string, path: string) {
  return page.waitForRequest((r) => r.method() === method && new URL(r.url()).pathname === path)
}

test('registering signs the new user in', async ({ page }) => {
  await mockApi(page, { loggedIn: false })
  await page.goto('/register')
  await page.getByLabel('Username').fill('newuser')
  await page.getByLabel('Password').fill('secret')
  await page.getByLabel('Code word').fill('invite')

  const registered = requestTo(page, 'POST', '/auth/register')
  const loggedIn = requestTo(page, 'POST', '/auth/login')
  await page.getByRole('button', { name: 'Create account' }).click()

  expect((await registered).postDataJSON()).toEqual({ username: 'newuser', password: 'secret', codeword: 'invite' })
  expect((await loggedIn).postDataJSON()).toEqual({ identifier: 'newuser', password: 'secret' })
  await expect(page.getByRole('button', { name: 'Open user menu' })).toBeVisible()
})

test('admin sees the code word and can change it', async ({ page }) => {
  await mockApi(page)
  await page.goto('/account')
  const section = page.getByRole('region', { name: 'Admin: sign-up code word' })
  await expect(section.getByText('secret', { exact: true })).toBeVisible()

  await section.getByRole('textbox').fill('new-invite')
  const saved = requestTo(page, 'PUT', '/admin/codeword')
  await section.locator('button[type=submit]').click()

  expect((await saved).postDataJSON()).toEqual({ codeword: 'new-invite' })
  await expect(section.getByText('The new code word is active now.')).toBeVisible()
})

test('changing the password keeps the user signed in', async ({ page }) => {
  await mockApi(page)
  await page.goto('/account')
  const section = page.getByRole('region', { name: 'Change password' })
  await section.getByLabel('Current password').fill('old')
  await section.getByLabel(/^New password/).fill('new')
  await section.getByLabel('Repeat new password').fill('new')

  const saved = requestTo(page, 'PUT', '/users/me/password')
  await section.getByRole('button', { name: 'Change password' }).click()

  expect((await saved).postDataJSON()).toEqual({ currentPassword: 'old', newPassword: 'new' })
  await expect(section.getByText('Your password has been changed.')).toBeVisible()
  await expect(page).toHaveURL(/\/account$/)
})

test('deleting the account asks for the password and leads to the login', async ({ page }) => {
  await mockApi(page)
  await page.goto('/account')
  await page.getByRole('region', { name: /delete/i }).getByRole('button').click()
  const dialog = page.getByRole('dialog', { name: 'Delete account?' })
  await dialog.getByLabel('Your password to confirm').fill('secret')

  const deleted = requestTo(page, 'DELETE', '/users/me')
  await dialog.getByRole('button', { name: 'Delete account permanently' }).click()

  expect((await deleted).postDataJSON()).toEqual({ password: 'secret' })
  await expect(page).toHaveURL(/\/login$/)
})
