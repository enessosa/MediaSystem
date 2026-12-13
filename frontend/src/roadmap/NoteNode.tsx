import { PencilIcon, TrashIcon } from '@primer/octicons-react'
import { IconButton } from '@primer/react'
import { NodeResizer, NodeToolbar, Position, type NodeProps } from '@xyflow/react'
import { memo, useState } from 'react'
import { NOTE_COLORS } from '../api/roadmaps'
import { useI18n } from '../i18n/useI18n'
import ConnectionHandles from './ConnectionHandles'
import type { NoteFlowNode } from './model'
import { useRoadmap } from './roadmapContext'
import styles from './Roadmap.module.css'

function NoteNode({ id, data, selected }: NodeProps<NoteFlowNode>) {
  const { selectedCount, checkpoint, updateNote, removeElements } = useRoadmap()
  const { t } = useI18n()
  const [draft, setDraft] = useState<string | null>(data.autoEdit ? data.text : null)
  const editing = draft !== null

  function startEditing() {
    setDraft(data.text)
  }

  function finishEditing() {
    if (draft === null) return
    if (draft !== data.text) updateNote(id, { text: draft, autoEdit: false })
    else if (data.autoEdit) updateNote(id, { autoEdit: false }, false)
    setDraft(null)
  }

  return (
    <>
      <NodeResizer
        isVisible={selected && !editing}
        minWidth={140}
        minHeight={64}
        onResizeStart={checkpoint}
        lineClassName={styles.resizeLine}
        handleClassName={styles.resizeHandle}
      />
      <NodeToolbar
        isVisible={selected && selectedCount === 1 && !editing}
        position={Position.Top}
        className={styles.nodeToolbar}
      >
        <div className={styles.swatches} role="group" aria-label={t.roadmap.noteColor}>
          {NOTE_COLORS.map((color) => (
            <button
              key={color}
              type="button"
              className={`${styles.swatch} ${styles[`swatch-${color}`]}`}
              aria-label={t.roadmap.colors[color]}
              aria-pressed={data.color === color}
              title={t.roadmap.colors[color]}
              onClick={() => updateNote(id, { color })}
            />
          ))}
        </div>
        <IconButton icon={PencilIcon} size="small" variant="invisible" aria-label={t.roadmap.editNote} onClick={startEditing} />
        <IconButton
          icon={TrashIcon}
          size="small"
          variant="invisible"
          aria-label={t.roadmap.deleteNote}
          onClick={() => removeElements([id], [])}
        />
      </NodeToolbar>
      <div
        className={`${styles.note} ${styles[`note-${data.color}`]} ${selected ? styles.selected : ''}`}
        onDoubleClick={(event) => {
          event.stopPropagation()
          startEditing()
        }}
      >
        <ConnectionHandles />
        {editing ? (
          <textarea
            className={`${styles.noteInput} nodrag nowheel nopan`}
            aria-label={t.roadmap.noteText}
            placeholder={t.roadmap.notePlaceholder}
            value={draft}
            autoFocus
            onFocus={(event) => event.currentTarget.select()}
            onChange={(event) => setDraft(event.target.value)}
            onBlur={finishEditing}
            onKeyDown={(event) => {
              event.stopPropagation()
              if (event.key === 'Escape' || (event.key === 'Enter' && (event.ctrlKey || event.metaKey))) {
                event.currentTarget.blur()
              }
            }}
          />
        ) : (
          <div className={`${styles.noteText} nowheel`}>
            {data.text || <span className={styles.notePlaceholder}>{t.roadmap.emptyNote}</span>}
          </div>
        )}
      </div>
    </>
  )
}

export default memo(NoteNode)
