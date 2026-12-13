import { CheckIcon, ImageIcon, PlusIcon, SearchIcon, SidebarCollapseIcon } from '@primer/octicons-react'
import { IconButton, Select, TextInput } from '@primer/react'
import { useState } from 'react'
import { Link } from 'react-router'
import { STATUSES, type Status, type UserEntryResponse } from '../api/media'
import StatusLabel from '../components/StatusLabel'
import { useI18n } from '../i18n/useI18n'
import styles from './Roadmap.module.css'

export const ENTRY_DRAG_TYPE = 'application/x-mediasystem-entry'

interface MediaPickerProps {
  entries: UserEntryResponse[]
  /** Eintrags-IDs, die schon auf dem Canvas liegen. */
  placed: Set<number>
  /** Titel des ausgewählten Mediums, hinter das neue Karten gehängt werden. */
  appendAfter: string | null
  showMediaType: boolean
  onAdd: (entry: UserEntryResponse) => void
  onFocus: (entryId: number) => void
  onClose: () => void
}

const STATUS_ORDER: Record<Status, number> = { PLANNED: 0, WATCHING: 1, COMPLETED: 2, DROPPED: 3 }

function MediaPicker({ entries, placed, appendAfter, showMediaType, onAdd, onFocus, onClose }: MediaPickerProps) {
  const { t } = useI18n()
  const [query, setQuery] = useState('')
  const [status, setStatus] = useState<Status | ''>('')
  const [hidePlaced, setHidePlaced] = useState(false)

  const needle = query.trim().toLowerCase()
  const visible = entries
    .filter((e) => status === '' || e.status === status)
    .filter((e) => !hidePlaced || !placed.has(e.id))
    .filter((e) => needle === '' || e.title.toLowerCase().includes(needle) || e.creator?.toLowerCase().includes(needle))
    .sort((a, b) => STATUS_ORDER[a.status] - STATUS_ORDER[b.status] || a.title.localeCompare(b.title))

  return (
    <aside className={styles.picker} aria-label={t.roadmap.pickerTitle}>
      <div className={styles.pickerHeader}>
        <h2 className={styles.pickerTitle}>{t.roadmap.pickerTitle}</h2>
        <IconButton icon={SidebarCollapseIcon} size="small" variant="invisible" aria-label={t.roadmap.hidePicker} onClick={onClose} />
      </div>
      <div className={styles.pickerFilters}>
        <TextInput
          leadingVisual={SearchIcon}
          placeholder={t.roadmap.pickerSearch}
          aria-label={t.roadmap.pickerSearch}
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          block
          size="small"
        />
        <div className={styles.pickerFilterRow}>
          <Select
            size="small"
            aria-label={t.myList.filterByStatus}
            value={status}
            onChange={(event) => setStatus(event.target.value as Status | '')}
          >
            <Select.Option value="">{t.roadmap.allStatuses}</Select.Option>
            {STATUSES.map((s) => (
              <Select.Option key={s} value={s}>
                {t.statuses[s]}
              </Select.Option>
            ))}
          </Select>
          <label className={styles.pickerCheckbox}>
            <input type="checkbox" checked={hidePlaced} onChange={(event) => setHidePlaced(event.target.checked)} />
            {t.roadmap.hidePlaced}
          </label>
        </div>
        <p className={styles.pickerHint}>{appendAfter ? t.roadmap.appendAfter(appendAfter) : t.roadmap.pickerHint}</p>
      </div>

      {entries.length === 0 ? (
        <div className={styles.pickerEmpty}>
          <p>{t.roadmap.pickerEmpty}</p>
          <Link to="/search">{t.myList.toSearch}</Link>
        </div>
      ) : visible.length === 0 ? (
        <div className={styles.pickerEmpty}>
          <p>{t.myList.noMatches}</p>
        </div>
      ) : (
        <ul className={styles.pickerList}>
          {visible.map((entry) => {
            const isPlaced = placed.has(entry.id)
            return (
              <li
                key={entry.id}
                className={`${styles.pickerItem} ${isPlaced ? styles.pickerItemPlaced : ''}`}
                draggable={!isPlaced}
                onDragStart={(event) => {
                  event.dataTransfer.setData(ENTRY_DRAG_TYPE, String(entry.id))
                  event.dataTransfer.effectAllowed = 'copy'
                }}
                title={isPlaced ? t.roadmap.alreadyPlaced : t.roadmap.dragHint}
              >
                {entry.coverUrl ? (
                  <img className={styles.pickerCover} src={entry.coverUrl} alt="" loading="lazy" draggable={false} />
                ) : (
                  <span className={`${styles.pickerCover} ${styles.pickerCoverPlaceholder}`} aria-hidden="true">
                    <ImageIcon size={16} />
                  </span>
                )}
                <span className={styles.pickerText}>
                  <span className={styles.pickerItemTitle}>{entry.title}</span>
                  <span className={styles.pickerItemMeta}>
                    {showMediaType && <span>{t.mediaTypes[entry.mediaType]}</span>}
                    <StatusLabel status={entry.status} />
                  </span>
                </span>
                {isPlaced ? (
                  <IconButton
                    icon={CheckIcon}
                    size="small"
                    variant="invisible"
                    aria-label={t.roadmap.showOnCanvas(entry.title)}
                    onClick={() => onFocus(entry.id)}
                  />
                ) : (
                  <IconButton
                    icon={PlusIcon}
                    size="small"
                    aria-label={t.roadmap.addToRoadmap(entry.title)}
                    onClick={() => onAdd(entry)}
                  />
                )}
              </li>
            )
          })}
        </ul>
      )}
    </aside>
  )
}

export default MediaPicker
