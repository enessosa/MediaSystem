import { apiFetch } from './client'
import type { MediaType } from './media'

/** ALL ist die allgemeine Roadmap, jeder Medientyp hat zusätzlich eine eigene, davon unabhängige. */
export type RoadmapScope = 'ALL' | MediaType

export type NoteColor = 'default' | 'red' | 'orange' | 'yellow' | 'green' | 'blue' | 'purple'

export const NOTE_COLORS: NoteColor[] = ['default', 'red', 'orange', 'yellow', 'green', 'blue', 'purple']

export interface SavedMediaNode {
  id: string
  type: 'media'
  x: number
  y: number
  entryId: number
  /** Stand beim Hinzufügen – damit die Karte lesbar bleibt, falls der Eintrag aus der Liste entfernt wird. */
  title: string
  coverUrl: string | null
  mediaType: MediaType
}

export interface SavedNoteNode {
  id: string
  type: 'note'
  x: number
  y: number
  width: number
  height: number
  text: string
  color: NoteColor
}

export type SavedNode = SavedMediaNode | SavedNoteNode

export interface SavedEdge {
  id: string
  source: string
  target: string
  sourceHandle: string | null
  targetHandle: string | null
  label: string
}

export interface RoadmapDocument {
  version: 1
  nodes: SavedNode[]
  edges: SavedEdge[]
}

export function roadmapPath(scope: RoadmapScope): string {
  return `/roadmaps/${scope}`
}

export function getRoadmap(scope: RoadmapScope): Promise<Partial<RoadmapDocument>> {
  return apiFetch<Partial<RoadmapDocument>>(roadmapPath(scope))
}

export function saveRoadmap(scope: RoadmapScope, document: RoadmapDocument): Promise<void> {
  return apiFetch<void>(roadmapPath(scope), {
    method: 'PUT',
    body: JSON.stringify(document),
  })
}
