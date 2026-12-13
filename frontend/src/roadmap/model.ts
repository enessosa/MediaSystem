import type { Edge, Node } from '@xyflow/react'
import type { MediaType } from '../api/media'
import type { NoteColor, RoadmapDocument, SavedEdge, SavedNode } from '../api/roadmaps'

export const MEDIA_CARD_WIDTH = 168
export const MEDIA_CARD_HEIGHT = 318
export const NOTE_DEFAULT_WIDTH = 240
export const NOTE_DEFAULT_HEIGHT = 140
export const GRID_SIZE = 24

export type MediaNodeData = {
  entryId: number
  title: string
  coverUrl: string | null
  mediaType: MediaType
}

export type NoteNodeData = {
  text: string
  color: NoteColor
  /** Nur im Editor: neue Notizen öffnen sich direkt zum Schreiben. Wird nicht gespeichert. */
  autoEdit?: boolean
}

export type MediaFlowNode = Node<MediaNodeData, 'media'>
export type NoteFlowNode = Node<NoteNodeData, 'note'>
export type RoadmapNode = MediaFlowNode | NoteFlowNode

export type RoadmapEdgeData = { label: string }
export type RoadmapEdge = Edge<RoadmapEdgeData, 'roadmap'>

/**
 * Eindeutige ID für Karten und Kanten. Bewusst ohne crypto.randomUUID(): das gibt es nur auf HTTPS oder
 * localhost, auf dem Heimserver (http://192.168…) fehlt es und jedes Hinzufügen schlug fehl.
 * getRandomValues ist dagegen überall verfügbar.
 */
export function newId(prefix: string): string {
  const bytes = crypto.getRandomValues(new Uint8Array(12))
  return `${prefix}-${Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('')}`
}

export function isMediaNode(node: RoadmapNode): node is MediaFlowNode {
  return node.type === 'media'
}

/** Gespeichertes Dokument → Knoten und Kanten für React Flow. Unbekanntes oder Kaputtes wird übersprungen. */
export function fromDocument(doc: Partial<RoadmapDocument>): { nodes: RoadmapNode[]; edges: RoadmapEdge[] } {
  const nodes: RoadmapNode[] = []
  for (const saved of doc.nodes ?? []) {
    if (saved.type === 'media') {
      nodes.push({
        id: saved.id,
        type: 'media',
        position: { x: saved.x, y: saved.y },
        data: { entryId: saved.entryId, title: saved.title, coverUrl: saved.coverUrl, mediaType: saved.mediaType },
      })
    } else if (saved.type === 'note') {
      nodes.push({
        id: saved.id,
        type: 'note',
        position: { x: saved.x, y: saved.y },
        width: saved.width,
        height: saved.height,
        data: { text: saved.text, color: saved.color },
      })
    }
  }
  const ids = new Set(nodes.map((n) => n.id))
  const edges: RoadmapEdge[] = (doc.edges ?? [])
    .filter((e) => ids.has(e.source) && ids.has(e.target))
    .map((e) => ({
      id: e.id,
      type: 'roadmap',
      source: e.source,
      target: e.target,
      sourceHandle: e.sourceHandle,
      targetHandle: e.targetHandle,
      data: { label: e.label ?? '' },
    }))
  return { nodes, edges }
}

/** Knoten und Kanten → Dokument fürs Backend. Nur was zur Roadmap gehört, keine Auswahl oder Editor-Zustände. */
export function toDocument(nodes: RoadmapNode[], edges: RoadmapEdge[]): RoadmapDocument {
  const savedNodes: SavedNode[] = nodes.map((node) => {
    const x = Math.round(node.position.x)
    const y = Math.round(node.position.y)
    if (isMediaNode(node)) {
      const { entryId, title, coverUrl, mediaType } = node.data
      return { id: node.id, type: 'media', x, y, entryId, title, coverUrl, mediaType }
    }
    return {
      id: node.id,
      type: 'note',
      x,
      y,
      width: Math.round(node.width ?? node.measured?.width ?? NOTE_DEFAULT_WIDTH),
      height: Math.round(node.height ?? node.measured?.height ?? NOTE_DEFAULT_HEIGHT),
      text: node.data.text,
      color: node.data.color,
    }
  })
  const savedEdges: SavedEdge[] = edges.map((edge) => ({
    id: edge.id,
    source: edge.source,
    target: edge.target,
    sourceHandle: edge.sourceHandle ?? null,
    targetHandle: edge.targetHandle ?? null,
    label: edge.data?.label ?? '',
  }))
  return { version: 1, nodes: savedNodes, edges: savedEdges }
}

/**
 * Pfeile gibt es nur zwischen zwei Medien (Reihenfolge). Alles, was eine Notiz berührt, ist eine
 * Anheftung und wird gestrichelt ohne Pfeilspitze gezeichnet.
 */
export function isSequenceEdge(edge: { source: string; target: string }, mediaIds: Set<string>): boolean {
  return mediaIds.has(edge.source) && mediaIds.has(edge.target)
}

/**
 * Schritt-Nummer je Medium: längster Weg über die Pfeile (parallele Zweige teilen sich eine Nummer).
 * Medien ohne Pfeil bekommen keine Nummer, ebenso alles, was in einem Kreis hängt.
 */
export function computeSteps(nodes: RoadmapNode[], edges: RoadmapEdge[]): Map<string, number> {
  const mediaIds = new Set(nodes.filter(isMediaNode).map((n) => n.id))
  const sequence = edges.filter((e) => isSequenceEdge(e, mediaIds) && e.source !== e.target)
  const involved = new Set(sequence.flatMap((e) => [e.source, e.target]))
  const indegree = new Map<string, number>()
  const outgoing = new Map<string, string[]>()
  for (const id of involved) {
    indegree.set(id, 0)
    outgoing.set(id, [])
  }
  for (const e of sequence) {
    indegree.set(e.target, (indegree.get(e.target) ?? 0) + 1)
    outgoing.get(e.source)!.push(e.target)
  }
  const layer = new Map<string, number>()
  const queue = [...involved].filter((id) => indegree.get(id) === 0)
  for (const id of queue) layer.set(id, 0)
  while (queue.length > 0) {
    const id = queue.shift()!
    for (const next of outgoing.get(id)!) {
      layer.set(next, Math.max(layer.get(next) ?? 0, layer.get(id)! + 1))
      const remaining = indegree.get(next)! - 1
      indegree.set(next, remaining)
      if (remaining === 0) queue.push(next)
    }
  }
  const steps = new Map<string, number>()
  for (const id of involved) {
    // Noch Eingänge übrig → Teil eines Kreises, keine eindeutige Reihenfolge.
    if (indegree.get(id) === 0 && layer.has(id)) steps.set(id, layer.get(id)! + 1)
  }
  return steps
}

const GAP_X = 96
const GAP_Y = 48

/**
 * Ordnet die Medien von links nach rechts in Schritten an: jede zusammenhängende Kette bekommt einen
 * eigenen Block, Medien ohne Pfeil landen in einer Reihe darunter. Angeheftete Notizen wandern mit.
 */
export function arrange(nodes: RoadmapNode[], edges: RoadmapEdge[]): RoadmapNode[] {
  const media = nodes.filter(isMediaNode)
  if (media.length === 0) return nodes
  const mediaIds = new Set(media.map((n) => n.id))
  const sequence = edges.filter((e) => isSequenceEdge(e, mediaIds) && e.source !== e.target)
  const steps = computeSteps(nodes, edges)

  // Zusammenhängende Ketten (Richtung egal) per Union-Find.
  const parent = new Map(media.map((n) => [n.id, n.id]))
  const find = (id: string): string => {
    let root = id
    while (parent.get(root) !== root) root = parent.get(root)!
    parent.set(id, root)
    return root
  }
  for (const e of sequence) parent.set(find(e.source), find(e.target))

  const byPosition = (a: MediaFlowNode, b: MediaFlowNode) => a.position.y - b.position.y || a.position.x - b.position.x
  const chained = media.filter((n) => sequence.some((e) => e.source === n.id || e.target === n.id))
  const loose = media.filter((n) => !chained.includes(n)).sort(byPosition)

  const groups = new Map<string, MediaFlowNode[]>()
  for (const node of chained) {
    const root = find(node.id)
    groups.set(root, [...(groups.get(root) ?? []), node])
  }
  const orderedGroups = [...groups.values()].sort((a, b) => byPosition([...a].sort(byPosition)[0], [...b].sort(byPosition)[0]))

  const originX = Math.min(...media.map((n) => n.position.x))
  const originY = Math.min(...media.map((n) => n.position.y))
  const target = new Map<string, { x: number; y: number }>()
  let offsetY = originY

  for (const group of orderedGroups) {
    // Knoten in Kreisen haben keinen Schritt: ans Ende ihrer Kette.
    const maxStep = Math.max(0, ...group.map((n) => steps.get(n.id) ?? 0))
    const columns = new Map<number, MediaFlowNode[]>()
    for (const node of group) {
      const column = (steps.get(node.id) ?? maxStep + 1) - 1
      columns.set(column, [...(columns.get(column) ?? []), node])
    }
    const tallest = Math.max(...[...columns.values()].map((c) => c.length))
    const blockHeight = tallest * (MEDIA_CARD_HEIGHT + GAP_Y)
    for (const [column, members] of columns) {
      members.sort(byPosition)
      const columnHeight = members.length * (MEDIA_CARD_HEIGHT + GAP_Y)
      const startY = offsetY + (blockHeight - columnHeight) / 2
      members.forEach((node, row) => {
        target.set(node.id, {
          x: originX + column * (MEDIA_CARD_WIDTH + GAP_X),
          y: startY + row * (MEDIA_CARD_HEIGHT + GAP_Y),
        })
      })
    }
    offsetY += blockHeight + GAP_Y
  }
  loose.forEach((node, index) => {
    target.set(node.id, { x: originX + index * (MEDIA_CARD_WIDTH + GAP_X / 2), y: offsetY })
  })

  // Notizen, die an einem Medium hängen, behalten ihren Abstand zu diesem Medium.
  const noteDelta = new Map<string, { x: number; y: number }>()
  for (const e of edges) {
    const [mediaId, noteId] = mediaIds.has(e.source) ? [e.source, e.target] : [e.target, e.source]
    if (!mediaIds.has(mediaId) || mediaIds.has(noteId) || noteDelta.has(noteId)) continue
    const before = media.find((n) => n.id === mediaId)!.position
    const after = target.get(mediaId)!
    noteDelta.set(noteId, { x: after.x - before.x, y: after.y - before.y })
  }

  return nodes.map((node) => {
    const moved = target.get(node.id)
    if (moved) return { ...node, position: moved }
    const delta = noteDelta.get(node.id)
    if (delta) return { ...node, position: { x: node.position.x + delta.x, y: node.position.y + delta.y } }
    return node
  })
}
