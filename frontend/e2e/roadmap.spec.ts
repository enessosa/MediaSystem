import { expect, test, type Page } from '@playwright/test'
import { mockApi } from './mockApi'

async function openListTab(page: Page) {
  await page.getByRole('complementary', { name: 'Add media' }).getByRole('button', { name: 'My list' }).click()
}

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
    await openListTab(page)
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
    await openListTab(page)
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
    await openListTab(page)
    const picker = page.getByRole('complementary', { name: 'Add media' })
    await expect(picker.getByRole('list', { name: 'My list' }).getByRole('listitem')).toHaveCount(2)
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

test.describe('roadmap search', () => {
  test.use({ viewport: { width: 1280, height: 900 } })

  test('a new search result is added to the list as planned and placed on the roadmap', async ({ page }) => {
    // Wie auf dem Heimserver über http://IP: dort gibt es crypto.randomUUID nicht.
    await page.addInitScript(() => {
      Object.defineProperty(Crypto.prototype, 'randomUUID', { value: undefined, configurable: true })
    })
    await mockApi(page)
    await page.goto('/roadmap')
    await expect(page.locator('.react-flow__node-media')).toHaveCount(3)
    await page.getByRole('search').getByRole('textbox').fill('movie')
    await page.getByRole('search').getByRole('textbox').press('Enter')
    const created = page.waitForRequest((r) => r.method() === 'POST' && r.url().endsWith('/media/entries'))
    await page.getByRole('button', { name: 'Add Brand New Movie to the roadmap' }).click()
    expect(((await created).postDataJSON() as { externalId: string }).externalId).toBe('900')
    await expect(page.locator('.react-flow__node-media')).toHaveCount(4)
    await expect(page.locator('.react-flow__node-media').filter({ hasText: 'Brand New Movie' })).toContainText('Planned')
    await expect(page.getByRole('button', { name: 'Show Brand New Movie on the canvas' })).toBeVisible()
  })

  test('a search result that is already in the list is not added twice', async ({ page }) => {
    await mockApi(page)
    await page.goto('/roadmap')
    await page.getByRole('search').getByRole('textbox').fill('title')
    await page.getByRole('search').getByRole('textbox').press('Enter')
    let posted = false
    page.on('request', (r) => {
      if (r.method() === 'POST' && r.url().endsWith('/media/entries')) posted = true
    })
    await page.getByRole('button', { name: 'Add Title 1 to the roadmap' }).click()
    await expect(page.locator('.react-flow__node-media')).toHaveCount(4)
    expect(posted).toBe(false)
  })

  test('dragging a search result onto the canvas adds it', async ({ page }) => {
    await mockApi(page)
    await page.goto('/roadmap')
    await page.getByRole('search').getByRole('textbox').fill('movie')
    await page.getByRole('search').getByRole('textbox').press('Enter')
    const item = page.getByRole('list', { name: 'Search results' }).getByRole('listitem').filter({ hasText: 'Brand New Movie' })
    await item.dragTo(page.locator('.react-flow__pane'), { targetPosition: { x: 500, y: 500 } })
    await expect(page.locator('.react-flow__node-media')).toHaveCount(4)
  })
})
