import { CheckCircleFillIcon, ImageIcon, LinkExternalIcon, StarFillIcon, TrashIcon } from '@primer/octicons-react'
import { IconButton } from '@primer/react'
import { NodeToolbar, Position, type NodeProps } from '@xyflow/react'
import { memo, useState } from 'react'
import StatusLabel from '../components/StatusLabel'
import { useI18n } from '../i18n/useI18n'
import ConnectionHandles from './ConnectionHandles'
import type { MediaFlowNode } from './model'
import { useRoadmap } from './roadmapContext'
import styles from './Roadmap.module.css'

function MediaNode({ id, data, selected }: NodeProps<MediaFlowNode>) {
  const { entries, steps, selectedCount, openEntry, removeElements } = useRoadmap()
  const { t } = useI18n()
  const [coverFailed, setCoverFailed] = useState(false)
  const entry = entries.get(data.entryId)
  const step = steps.get(id)
  const title = entry?.mediaItem.title ?? data.title
  const coverUrl = entry?.mediaItem.coverUrl ?? data.coverUrl
  const completed = entry?.status === 'COMPLETED'

  const classes = [styles.mediaCard]
  if (selected) classes.push(styles.selected)
  if (!entry) classes.push(styles.missing)
  if (completed) classes.push(styles.completed)

  return (
    <>
      <NodeToolbar isVisible={selected && selectedCount === 1} position={Position.Top} className={styles.nodeToolbar}>
        {entry && (
          <IconButton
            icon={LinkExternalIcon}
            size="small"
            variant="invisible"
            aria-label={t.roadmap.openDetails}
            onClick={() => openEntry(entry.id)}
          />
        )}
        <IconButton
          icon={TrashIcon}
          size="small"
          variant="invisible"
          aria-label={t.roadmap.removeFromRoadmap}
          onClick={() => removeElements([id], [])}
        />
      </NodeToolbar>
      <div
        className={classes.join(' ')}
        onDoubleClick={() => entry && openEntry(entry.id)}
        title={entry ? t.roadmap.doubleClickToOpen : t.roadmap.notInList}
      >
        <ConnectionHandles />
        {step !== undefined && (
          <span className={styles.step} aria-label={t.roadmap.step(step)}>
            {step}
          </span>
        )}
        <div className={styles.coverFrame}>
          {coverUrl && !coverFailed ? (
            <img
              className={styles.cover}
              src={coverUrl}
              alt={t.media.coverOf(title)}
              draggable={false}
              loading="lazy"
              onError={() => setCoverFailed(true)}
            />
          ) : (
            <div className={styles.coverPlaceholder} aria-hidden="true">
              <ImageIcon size={40} />
            </div>
          )}
          {completed && (
            <span className={styles.doneBadge} aria-hidden="true">
              <CheckCircleFillIcon size={20} />
            </span>
          )}
        </div>
        <div className={styles.mediaBody}>
          <span className={styles.mediaTitle}>{title}</span>
          <span className={styles.mediaMeta}>
            {[t.mediaTypes[entry?.mediaItem.mediaType ?? data.mediaType], entry?.mediaItem.releaseYear].filter(Boolean).join(' · ')}
          </span>
          <span className={styles.mediaStatus}>
            {entry ? (
              <>
                <StatusLabel status={entry.status} />
                {entry.rating !== null && (
                  <span className={styles.rating}>
                    <StarFillIcon size={12} />
                    {entry.rating}
                  </span>
                )}
              </>
            ) : (
              <span className={styles.missingHint}>{t.roadmap.notInList}</span>
            )}
          </span>
        </div>
      </div>
    </>
  )
}

export default memo(MediaNode)
