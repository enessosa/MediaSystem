import { useMemo } from 'react'
import { ENTRIES_PATH, mediaKey, type UserEntry } from '../api/media'
import { useApi } from './useApi'

/**
 * Welche Medien schon in der eigenen Liste sind: mediaKey(sourceType, externalId, mediaType) → Eintrags-ID.
 * Selbst angelegte Einträge (ohne externalId) können nie einem Suchergebnis entsprechen und fehlen deshalb.
 */
export function useListedEntries(): Map<string, number> {
  const { data: entries } = useApi<UserEntry[]>(ENTRIES_PATH)

  return useMemo(() => {
    const listed = new Map<string, number>()
    for (const { id, mediaItem } of entries ?? []) {
      if (mediaItem.externalId !== null) {
        listed.set(mediaKey(mediaItem.sourceType, mediaItem.externalId, mediaItem.mediaType), id)
      }
    }
    return listed
  }, [entries])
}
