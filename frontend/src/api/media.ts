import { apiFetch } from './client'

export type MediaType = 'ANIME' | 'MANGA' | 'BOOK' | 'SERIES' | 'MOVIE' | 'GAME'
export type Status = 'WATCHING' | 'COMPLETED' | 'PLANNED' | 'DROPPED'
export type SourceType = 'ANILIST' | 'TMDB' | 'OPENLIBRARY' | 'RAWG' | 'MANUAL'

export const MEDIA_TYPES: MediaType[] = ['ANIME', 'MANGA', 'SERIES', 'MOVIE', 'BOOK', 'GAME']
export const STATUSES: Status[] = ['WATCHING', 'PLANNED', 'COMPLETED', 'DROPPED']

export interface MediaItem {
  /** null, solange das Medium nicht gespeichert ist (Suchergebnisse, Details vom Provider). */
  id: number | null
  title: string
  description: string | null
  releaseYear: number | null
  mediaType: MediaType
  creator: string | null
  coverUrl: string | null
  sourceType: SourceType
  /** null bei selbst angelegten Medien (MANUAL). */
  externalId: string | null
}

export interface SearchResult {
  items: MediaItem[]
  /** Gesuchte Medientypen, deren Provider gerade ausgefallen ist. */
  failedTypes: MediaType[]
}

export interface UserEntry {
  id: number
  status: Status
  rating: number | null
  note: string | null
  addedAt: string
  mediaItem: MediaItem
}

/**
 * Natürlicher Schlüssel eines Mediums über alle Systeme hinweg – verbindet Suchergebnisse mit Listeneinträgen.
 * Der Typ gehört dazu, weil TMDB dieselbe ID für einen Film und eine Serie vergeben kann.
 */
export function mediaKey(sourceType: SourceType, externalId: string, mediaType: MediaType): string {
  return `${sourceType}:${mediaType}:${externalId}`
}

export function searchPath(query: string, mediaTypes: MediaType[]): string {
  const params = new URLSearchParams({ q: query })
  if (mediaTypes.length > 0) params.set('mediaTypes', mediaTypes.join(','))
  return `/media/search?${params}`
}

export function mediaDetailPath(sourceType: string, externalId: string, mediaType: string | null): string {
  const params = new URLSearchParams({ sourceType, externalId })
  if (mediaType) params.set('mediaType', mediaType)
  return `/media/items?${params}`
}

/** Medientypen, die gerade durchsuchbar sind (Provider ohne API-Key fallen weg). */
export const AVAILABLE_TYPES_PATH = '/media/available-types'

export const ENTRIES_PATH = '/media/entries'

export function addToList(item: Omit<MediaItem, 'id'>): Promise<UserEntry> {
  return apiFetch<UserEntry>(ENTRIES_PATH, {
    method: 'POST',
    body: JSON.stringify(item),
  })
}

/** Nur Status, Bewertung und Notiz lassen sich ändern, alles andere ignoriert das Backend. */
export function updateEntry(id: number, changes: Pick<UserEntry, 'status' | 'rating' | 'note'>): Promise<UserEntry> {
  return apiFetch<UserEntry>(`${ENTRIES_PATH}/${id}`, {
    method: 'PUT',
    body: JSON.stringify(changes),
  })
}

export function deleteEntry(id: number): Promise<void> {
  return apiFetch<void>(`${ENTRIES_PATH}/${id}`, { method: 'DELETE' })
}
