import { ArrowSwitchIcon, TagIcon, TrashIcon } from '@primer/octicons-react'
import { IconButton } from '@primer/react'
import { BaseEdge, EdgeLabelRenderer, getBezierPath, type EdgeProps } from '@xyflow/react'
import { memo, useRef, useState } from 'react'
import { useI18n } from '../i18n/useI18n'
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

function RoadmapEdgeView(props: EdgeProps<RoadmapEdge>) {
  const { id, source, target, selected, data, markerEnd } = props
  const { mediaIds, selectedCount, editingEdgeId, setEditingEdgeId, updateEdgeLabel, reverseEdge, removeElements } =
    useRoadmap()
  const { t } = useI18n()
  const [path, labelX, labelY] = getBezierPath(props)
  const sequence = isSequenceEdge({ source, target }, mediaIds)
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
