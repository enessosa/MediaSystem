import { expect, test } from '@playwright/test'
import { mockApi } from './mockApi'

test.use({ viewport: { width: 1280, height: 800 } })

test('list shows and filters by the nested media data', async ({ page }) => {
  await mockApi(page)
  await page.goto('/list?type=MOVIE')
  const rows = page.getByRole('list', { name: 'Entries' }).getByRole('listitem')
  await expect(rows).toHaveCount(2)
  await expect(rows.filter({ hasText: 'Title 1' })).toContainText('2023 · Madhouse Studio')
})

test('entry detail shows its media and saves only status, rating and note', async ({ page }) => {
  await mockApi(page)
  await page.goto('/entries/2')
  await expect(page.getByRole('heading', { name: 'Title 1' })).toBeVisible()
  await expect(page.locator('main')).toContainText('2023 · Madhouse Studio')

  const saved = page.waitForRequest((r) => r.method() === 'PUT' && r.url().endsWith('/media/entries/2'))
  await page.getByRole('button', { name: 'Edit', exact: true }).click()
  const dialog = page.getByRole('dialog')
  await expect(dialog).toContainText('Title 1')
  await dialog.getByLabel('Rating').selectOption('9')
  await dialog.getByLabel('Note').fill('Great')
  await dialog.getByRole('button', { name: 'Save' }).click()
  expect((await saved).postDataJSON()).toEqual({ status: 'PLANNED', rating: 9, note: 'Great' })
})
