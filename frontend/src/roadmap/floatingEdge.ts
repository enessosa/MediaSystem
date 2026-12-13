import { Position } from '@xyflow/react'

/** Rechteck eines Knotens in Flow-Koordinaten. */
export interface NodeRect {
  x: number
  y: number
  width: number
  height: number
}

export interface EdgeAnchor {
  x: number
  y: number
  position: Position
}

const OPPOSITE: Record<Position, Position> = {
  [Position.Top]: Position.Bottom,
  [Position.Bottom]: Position.Top,
  [Position.Left]: Position.Right,
  [Position.Right]: Position.Left,
}

function center(rect: NodeRect) {
  return { x: rect.x + rect.width / 2, y: rect.y + rect.height / 2 }
}

/** Mitte der gewählten Seite, optional um `gap` px nach außen verschoben. */
export function sideAnchor(rect: NodeRect, position: Position, gap = 0): EdgeAnchor {
  const c = center(rect)
  switch (position) {
    case Position.Top:
      return { x: c.x, y: rect.y - gap, position }
    case Position.Bottom:
      return { x: c.x, y: rect.y + rect.height + gap, position }
    case Position.Left:
      return { x: rect.x - gap, y: c.y, position }
    case Position.Right:
      return { x: rect.x + rect.width + gap, y: c.y, position }
  }
}

/**
 * Seite der Quelle, die zum Ziel zeigt (wie im Obsidian-Canvas). Der Abstand der Mittelpunkte wird
 * durch die halbe Summe der Größen geteilt, damit hohe Karten nicht ständig "oben/unten" wählen.
 */
export function facingSide(source: NodeRect, target: NodeRect): Position {
  const s = center(source)
  const t = center(target)
  const dx = (t.x - s.x) / Math.max((source.width + target.width) / 2, 1)
  const dy = (t.y - s.y) / Math.max((source.height + target.height) / 2, 1)
  if (Math.abs(dx) >= Math.abs(dy)) return dx >= 0 ? Position.Right : Position.Left
  return dy >= 0 ? Position.Bottom : Position.Top
}

/** Ankerpunkte für beide Enden; das Ziel bekommt `targetGap` px Luft für die Pfeilspitze. */
export function floatingAnchors(
  source: NodeRect,
  target: NodeRect,
  targetGap = 0,
): { source: EdgeAnchor; target: EdgeAnchor } {
  const sourceSide = facingSide(source, target)
  return {
    source: sideAnchor(source, sourceSide),
    target: sideAnchor(target, OPPOSITE[sourceSide], targetGap),
  }
}
