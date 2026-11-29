import type { Page } from '@playwright/test'

const API = 'http://localhost:8080'

const longText = 'A fairly long description that spans several lines to see how text behaves on narrow screens. '.repeat(3)

function item(i: number) {
  return {
    title: i === 0 ? 'Frieren: Beyond Journey’s End – The Extraordinarily Long Subtitle Edition' : `Title ${i}`,
    description: longText,
    releaseYear: 2023,
    mediaType: (['ANIME', 'MOVIE', 'BOOK', 'GAME'] as const)[i % 4],
    creator: 'Madhouse Studio',
    coverUrl: null,
    sourceType: 'ANILIST',
    externalId: String(100 + i),
  }
}

const entries = Array.from({ length: 6 }, (_, i) => ({
  ...item(i),
  id: i + 1,
  status: (['WATCHING', 'PLANNED', 'COMPLETED', 'DROPPED'] as const)[i % 4],
  rating: i % 2 ? 8 : null,
  note: i % 2 ? longText : null,
  addedAt: `2026-11-0${i + 1}T10:00:00Z`,
  mediaItemid: i + 1,
}))

const responses: Record<string, unknown> = {
  // Absichtlich langer Name ohne Leerzeichen: der darf auf dem Handy nicht über den Rand laufen.
  '/users/me': { id: 1, username: 'a_user_with_a_really_long_name', admin: true },
  '/media/entries': entries,
  '/media/available-types': ['ANIME', 'MANGA', 'SERIES', 'MOVIE', 'BOOK'],
  '/media/search': Array.from({ length: 5 }, (_, i) => item(i)),
  '/media/items': item(0),
  '/admin/codeword': { codeword: 'secret' },
}

/** Beantwortet alle Backend-Aufrufe mit festen Testdaten; loggedIn=false simuliert eine fehlende Session. */
export async function mockApi(page: Page, { loggedIn = true } = {}) {
  await page.route(`${API}/**`, (route) => {
    if (!loggedIn) return route.fulfill({ status: 401, body: '' })
    const body = responses[new URL(route.request().url()).pathname]
    return body === undefined ? route.fulfill({ status: 404, body: '' }) : route.fulfill({ json: body })
  })
}
