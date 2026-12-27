import type { Page } from '@playwright/test'

const API = 'http://localhost:8080'

const longText = 'A fairly long description that spans several lines to see how text behaves on narrow screens. '.repeat(3)

function item(i: number) {
  return {
    id: null,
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
  id: i + 1,
  status: (['WATCHING', 'PLANNED', 'COMPLETED', 'DROPPED'] as const)[i % 4],
  rating: i % 2 ? 8 : null,
  note: i % 2 ? longText : null,
  addedAt: `2026-11-0${i + 1}T10:00:00Z`,
  mediaItem: { ...item(i), id: i + 1 },
}))

// Medien 1 → 3 mit Pfeil, Medium 5 ohne Pfeil, eine Notiz gestrichelt an Medium 1.
const roadmap = {
  version: 1,
  nodes: [
    { id: 'm1', type: 'media', x: 0, y: 0, entryId: 1, title: 'Title 0', coverUrl: null, mediaType: 'ANIME' },
    { id: 'm3', type: 'media', x: 280, y: 0, entryId: 3, title: 'Title 2', coverUrl: null, mediaType: 'BOOK' },
    { id: 'm5', type: 'media', x: 560, y: 0, entryId: 5, title: 'Title 4', coverUrl: null, mediaType: 'ANIME' },
    { id: 'n1', type: 'note', x: 0, y: 380, width: 240, height: 120, text: 'Watch the movie in between', color: 'yellow' },
  ],
  edges: [
    { id: 'e1', source: 'm1', target: 'm3', sourceHandle: 'right', targetHandle: 'left', label: 'then' },
    { id: 'e2', source: 'm1', target: 'n1', sourceHandle: 'bottom', targetHandle: 'top', label: '' },
  ],
}

const responses: Record<string, unknown> = {
  // Absichtlich langer Name ohne Leerzeichen: der darf auf dem Handy nicht über den Rand laufen.
  '/users/me': { id: 1, username: 'a_user_with_a_really_long_name', admin: true },
  '/media/entries': entries,
  '/media/available-types': ['ANIME', 'MANGA', 'SERIES', 'MOVIE', 'BOOK'],
  // Die ersten fünf sind schon in der Liste, das letzte ist neu.
  '/media/search': [
    ...Array.from({ length: 5 }, (_, i) => item(i)),
    { ...item(1), title: 'Brand New Movie', mediaType: 'MOVIE', externalId: '900' },
  ],
  '/media/items': item(0),
  '/admin/codeword': { codeword: 'secret' },
  '/roadmaps/ALL': roadmap,
  '/roadmaps/ANIME': { nodes: [], edges: [] },
}

/** Beantwortet alle Backend-Aufrufe mit festen Testdaten; loggedIn=false simuliert eine fehlende Session. */
export async function mockApi(page: Page, { loggedIn = true } = {}) {
  await page.route(`${API}/**`, (route) => {
    if (!loggedIn) return route.fulfill({ status: 401, body: '' })
    const request = route.request()
    if (request.method() === 'POST' && new URL(request.url()).pathname === '/media/entries') {
      // Neuer Eintrag landet wie im Backend als "geplant" in der Liste.
      const body = request.postDataJSON() as object
      return route.fulfill({
        json: {
          id: 99,
          status: 'PLANNED',
          rating: null,
          note: null,
          addedAt: '2026-12-13T10:00:00Z',
          mediaItem: { ...body, id: 99 },
        },
      })
    }
    const body = responses[new URL(route.request().url()).pathname]
    return body === undefined ? route.fulfill({ status: 404, body: '' }) : route.fulfill({ json: body })
  })
}
