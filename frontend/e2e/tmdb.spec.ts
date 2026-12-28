import { expect, test } from '@playwright/test'
import { mockApi } from './mockApi'

const API = 'http://localhost:8080'

const series = {
  id: null,
  title: 'The Series',
  description: null,
  releaseYear: 2008,
  mediaType: 'SERIES',
  creator: null,
  coverUrl: null,
  sourceType: 'TMDB',
  externalId: '42',
}
const movie = { ...series, title: 'The Movie', releaseYear: 1999, mediaType: 'MOVIE' }

test('a movie and a series with the same TMDB id are kept apart', async ({ page }) => {
  await mockApi(page)
  await page.route(`${API}/media/search?**`, (route) => route.fulfill({ json: { items: [series, movie], failedTypes: [] } }))
  await page.route(`${API}/media/entries`, (route) =>
    route.fulfill({
      json: [
        {
          id: 1,
          status: 'PLANNED',
          rating: null,
          note: null,
          addedAt: '2026-11-01T10:00:00Z',
          mediaItem: { ...series, id: 1 },
        },
      ],
    }),
  )
  await page.route(`${API}/media/items?**`, (route) => {
    const mediaType = new URL(route.request().url()).searchParams.get('mediaType')
    return route.fulfill({ json: mediaType === 'MOVIE' ? movie : series })
  })

  await page.goto('/search?q=the')
  const rows = page.getByRole('list', { name: 'Search results' }).getByRole('listitem')
  await expect(rows.filter({ hasText: 'The Series' }).getByRole('button', { name: 'Add to list' })).toHaveCount(0)
  await expect(rows.filter({ hasText: 'The Movie' }).getByRole('button', { name: 'Add to list' })).toBeVisible()

  await rows.filter({ hasText: 'The Movie' }).getByRole('link', { name: 'The Movie' }).click()
  await expect(page).toHaveURL(/\/media\/TMDB\/42\?mediaType=MOVIE/)
  await expect(page.getByRole('heading', { name: 'The Movie' })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Add to list' })).toBeVisible()
})
