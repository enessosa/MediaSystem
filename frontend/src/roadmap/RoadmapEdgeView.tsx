import { ArrowSwitchIcon, TagIcon, TrashIcon } from '@primer/octicons-react'
import { IconButton } from '@primer/react'
import {
  BaseEdge,
  EdgeLabelRenderer,
  getBezierPath,
  useInternalNode,
  type EdgeProps,
  type InternalNode,
} from '@xyflow/react'
import { memo, useRef, useState } from 'react'
import { useI18n } from '../i18n/useI18n'
import { floatingAnchors, type NodeRect } from './floatingEdge'
import { isSequenceEdge, type RoadmapEdge } from './model'
import { useRoadmap } from './roadmapContext'
import styles from './Roadmap.module.css'

/** Eigene Komponente, damit der Entwurf bei jedem Öffnen frisch vom aktuellen Label startet. */
function EdgeLabelInput({ initial, onDone }: { initial: string; onDone: (value: string | null) => void }) {
  const { t } = useI18n()
  const [draft, setDraft] = useState(initial)
  // Enter schließt das Feld; das folgende Blur darf nicht noch einmal speichern.
  const done = useRef(false)
  function complete(value: string | null) {
    if (done.current) return
    done.current = true
    onDone(value)
  }
  return (
    <input
      className={styles.edgeLabelInput}
      aria-label={t.roadmap.edgeLabel}
      placeholder={t.roadmap.edgeLabelPlaceholder}
      value={draft}
      autoFocus
      onChange={(event) => setDraft(event.target.value)}
      onBlur={() => complete(draft)}
      onKeyDown={(event) => {
        event.stopPropagation()
        if (event.key === 'Enter') complete(draft)
        if (event.key === 'Escape') complete(null)
      }}
    />
  )
}

/** Luft zwischen Pfeilspitze und Kartenrand, damit die Spitze sichtbar bleibt. */
const ARROW_GAP = 3

/** Rechteck aus dem internen Knoten; null, solange er noch nicht gemessen ist. */
function nodeRect(node: InternalNode | undefined): NodeRect | null {
  const width = node?.measured.width
  const height = node?.measured.height
  if (!node || !width || !height) return null
  const { x, y } = node.internals.positionAbsolute
  return { x, y, width, height }
}

function RoadmapEdgeView(props: EdgeProps<RoadmapEdge>) {
  const { id, source, target, selected, data, markerEnd } = props
  const { mediaIds, selectedCount, editingEdgeId, setEditingEdgeId, updateEdgeLabel, reverseEdge, removeElements } =
    useRoadmap()
  const { t } = useI18n()
  const sequence = isSequenceEdge({ source, target }, mediaIds)
  const sourceRect = nodeRect(useInternalNode(source))
  const targetRect = nodeRect(useInternalNode(target))
  // Seiten dynamisch wählen (Obsidian-Stil); ohne Maße die gespeicherten Anfasser nutzen.
  const anchors =
    sourceRect && targetRect ? floatingAnchors(sourceRect, targetRect, sequence ? ARROW_GAP : 0) : null
  const [path, labelX, labelY] = getBezierPath(
    anchors
      ? {
          sourceX: anchors.source.x,
          sourceY: anchors.source.y,
          sourcePosition: anchors.source.position,
          targetX: anchors.target.x,
          targetY: anchors.target.y,
          targetPosition: anchors.target.position,
        }
      : props,
  )
  const label = data?.label ?? ''
  const editing = editingEdgeId === id
  const showToolbar = selected && selectedCount === 1 && !editing

  function finish(value: string | null) {
    if (value !== null && value.trim() !== label) updateEdgeLabel(id, value.trim())
    setEditingEdgeId(null)
  }

  return (
    <>
      <BaseEdge
        id={id}
        path={path}
        markerEnd={sequence ? markerEnd : undefined}
        interactionWidth={24}
        className={`${styles.edgePath} ${sequence ? '' : styles.attachment} ${selected ? styles.edgeSelected : ''}`}
      />
      {(label || editing || showToolbar) && (
        <EdgeLabelRenderer>
          <div
            className={`${styles.edgeLabelWrap} nodrag nopan`}
            style={{ transform: `translate(-50%, -50%) translate(${labelX}px, ${labelY}px)` }}
          >
            {editing ? (
              <EdgeLabelInput initial={label} onDone={finish} />
            ) : (
              label && (
                <span
                  className={`${styles.edgeLabel} ${selected ? styles.edgeLabelSelected : ''}`}
                  onDoubleClick={() => setEditingEdgeId(id)}
                >
                  {label}
                </span>
              )
            )}
            {showToolbar && (
              <div className={styles.edgeToolbar}>
                <IconButton
                  icon={TagIcon}
                  size="small"
                  variant="invisible"
                  aria-label={label ? t.roadmap.editEdgeLabel : t.roadmap.addEdgeLabel}
                  onClick={() => setEditingEdgeId(id)}
                />
                {sequence && (
                  <IconButton
                    icon={ArrowSwitchIcon}
                    size="small"
                    variant="invisible"
                    aria-label={t.roadmap.reverseEdge}
                    onClick={() => reverseEdge(id)}
                  />
                )}
                <IconButton
                  icon={TrashIcon}
                  size="small"
                  variant="invisible"
                  aria-label={t.roadmap.deleteEdge}
                  onClick={() => removeElements([], [id])}
                />
              </div>
            )}
          </div>
        </EdgeLabelRenderer>
      )}
    </>
  )
}

export default memo(RoadmapEdgeView)
