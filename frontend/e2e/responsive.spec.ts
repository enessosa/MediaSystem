import { expect, test, type Page } from '@playwright/test'
import { mockApi } from './mockApi'

const appPages = ['/', '/search', '/search?q=frieren', '/list', '/entries/2', '/media/ANILIST/100', '/account', '/about', '/roadmap']
const publicPages = ['/login', '/register', '/does-not-exist']

async function horizontalOverflow(page: Page): Promise<number> {
  await page.waitForLoadState('networkidle')
  return page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)
}

test.describe('mobile (320px)', () => {
  test.use({ viewport: { width: 320, height: 568 }, isMobile: true, hasTouch: true })

  for (const path of appPages) {
    test(`${path} has no horizontal overflow`, async ({ page }) => {
      await mockApi(page)
      await page.goto(path)
      await expect(page.locator('main')).toBeVisible()
      expect(await horizontalOverflow(page)).toBe(0)
    })
  }

  for (const path of publicPages) {
    test(`${path} has no horizontal overflow`, async ({ page }) => {
      await mockApi(page, { loggedIn: false })
      await page.goto(path)
      expect(await horizontalOverflow(page)).toBe(0)
    })
  }

  test('status filter collapses into a dropdown', async ({ page }) => {
    await mockApi(page)
    await page.goto('/list')
    const filter = page.getByRole('button', { name: /All \(6\)/ })
    await expect(filter).toBeVisible()
    await filter.click()
    await page.getByRole('menuitemradio', { name: /Planned/ }).click()
    await expect(page).toHaveURL(/status=PLANNED/)
  })

  test('add-to-list button sits below the search result text', async ({ page }) => {
    await mockApi(page)
    await page.goto('/search?q=frieren')
    const row = page.getByRole('list', { name: 'Search results' }).getByRole('listitem').first()
    const title = await row.getByRole('link').first().boundingBox()
    const button = await row.getByRole('button').boundingBox()
    expect(title && button && button.y).toBeGreaterThan(title!.y + title!.height)
  })
})

test.describe('desktop (1280px) keeps its layout', () => {
  test.use({ viewport: { width: 1280, height: 800 } })

  test('header search keeps its fixed width and results keep the button beside the text', async ({ page }) => {
    await mockApi(page)
    await page.goto('/search?q=frieren')
    const trigger = page.getByRole('button', { name: 'Search media...' })
    expect((await trigger.boundingBox())?.width).toBe(280)

    const row = page.getByRole('list', { name: 'Search results' }).getByRole('listitem').first()
    const title = await row.getByRole('link').first().boundingBox()
    const button = await row.getByRole('button').boundingBox()
    expect(button!.x).toBeGreaterThan(title!.x + title!.width)
    expect(button!.y).toBeLessThan(title!.y + title!.height)
  })

  test('status filter stays a segmented control', async ({ page }) => {
    await mockApi(page)
    await page.goto('/list')
    await expect(page.getByRole('button', { name: /Completed \(1\)/ })).toBeVisible()
  })

  for (const path of [...appPages]) {
    test(`${path} has no horizontal overflow`, async ({ page }) => {
      await mockApi(page)
      await page.goto(path)
      expect(await horizontalOverflow(page)).toBe(0)
    })
  }
})
