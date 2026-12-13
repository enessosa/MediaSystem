import { expect, test } from '@playwright/test'
import { mockApi } from './mockApi'

test.describe('roadmap', () => {
  test.use({ viewport: { width: 1280, height: 900 } })

  test('shows the saved cards, order steps, arrows and the pinned note', async ({ page }) => {
    await mockApi(page)
    await page.goto('/roadmap')
    const canvas = page.getByRole('application').or(page.locator('.react-flow'))
    await expect(canvas.first()).toBeVisible()
    await expect(page.locator('.react-flow__node-media')).toHaveCount(3)
    await expect(page.locator('.react-flow__node-note')).toContainText('Watch the movie in between')
    await expect(page.getByLabel('Step 1')).toBeVisible()
    await expect(page.getByLabel('Step 2')).toBeVisible()
    await expect(page.locator('.react-flow__edge')).toHaveCount(2)
    await expect(page.getByText('then', { exact: true })).toBeVisible()
    await expect(page.getByText('1 of 3 completed')).toBeVisible()
  })

  test('adding media from the list saves the roadmap', async ({ page }) => {
    await mockApi(page)
    await page.goto('/roadmap')
    await expect(page.locator('.react-flow__node-media')).toHaveCount(3)
    const saved = page.waitForRequest((r) => r.method() === 'PUT' && r.url().endsWith('/roadmaps/ALL'))
    await page.getByRole('button', { name: 'Add Title 1 to the roadmap' }).click()
    await expect(page.locator('.react-flow__node-media')).toHaveCount(4)
    const body = (await saved).postDataJSON() as { nodes: { entryId?: number }[] }
    expect(body.nodes.some((n) => n.entryId === 2)).toBe(true)
    await expect(page.getByRole('status')).toHaveText('Saved')
  })

  test('undo removes the card that was just added', async ({ page }) => {
    await mockApi(page)
    await page.goto('/roadmap')
    await expect(page.locator('.react-flow__node-media')).toHaveCount(3)
    await page.getByRole('button', { name: 'Add Title 1 to the roadmap' }).click()
    await expect(page.locator('.react-flow__node-media')).toHaveCount(4)
    await page.getByRole('button', { name: /^Undo/ }).click()
    await expect(page.locator('.react-flow__node-media')).toHaveCount(3)
  })

  test('a category roadmap only offers media of its own type and is independent', async ({ page }) => {
    await mockApi(page)
    await page.goto('/roadmap/anime')
    await expect(page.locator('.react-flow__node')).toHaveCount(0)
    await expect(page.getByText('Your roadmap is still empty')).toBeVisible()
    const picker = page.getByRole('complementary', { name: 'Your media' })
    await expect(picker.getByRole('listitem')).toHaveCount(2)
  })

  test('the note toolbar changes the colour', async ({ page }) => {
    await mockApi(page)
    await page.goto('/roadmap')
    await page.locator('.react-flow__node-note').click()
    await page.getByRole('button', { name: 'Purple' }).click()
    await expect(page.getByRole('button', { name: 'Purple' })).toHaveAttribute('aria-pressed', 'true')
  })
})

test('deleting a card with the keyboard is undone in one step', async ({ page }) => {
  await page.setViewportSize({ width: 1280, height: 900 })
  await mockApi(page)
  await page.goto('/roadmap')
  await page.locator('.react-flow__node-media').first().click()
  await page.keyboard.press('Delete')
  await expect(page.locator('.react-flow__node-media')).toHaveCount(2)
  await expect(page.locator('.react-flow__edge')).toHaveCount(0)
  await page.keyboard.press('Control+z')
  await expect(page.locator('.react-flow__node-media')).toHaveCount(3)
  await expect(page.locator('.react-flow__edge')).toHaveCount(2)
})
