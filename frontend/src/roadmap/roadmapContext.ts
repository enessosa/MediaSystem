import { createContext, useContext } from 'react'
import type { UserEntryResponse } from '../api/media'
import type { NoteNodeData } from './model'

/** Was Karten und Kanten vom Editor brauchen, ohne es durch React Flow durchreichen zu müssen. */
export interface RoadmapContextValue {
  /** Live-Daten der eigenen Liste (Status, Rating) je Eintrags-ID. */
  entries: Map<number, UserEntryResponse>
  steps: Map<string, number>
  mediaIds: Set<string>
  /** Wie viele Elemente gerade ausgewählt sind: Toolbars erscheinen nur bei genau einem. */
  selectedCount: number
  editingEdgeId: string | null
  setEditingEdgeId: (id: string | null) => void
  /** Merkt den aktuellen Stand für Rückgängig, bevor eine Änderung beginnt. */
  checkpoint: () => void
  updateNote: (id: string, patch: Partial<NoteNodeData>, record?: boolean) => void
  removeElements: (nodeIds: string[], edgeIds: string[]) => void
  updateEdgeLabel: (id: string, label: string) => void
  reverseEdge: (id: string) => void
  openEntry: (entryId: number) => void
}

export const RoadmapContext = createContext<RoadmapContextValue | null>(null)

export function useRoadmap(): RoadmapContextValue {
  const value = useContext(RoadmapContext)
  if (value === null) throw new Error('useRoadmap must be used inside RoadmapContext')
  return value
}
