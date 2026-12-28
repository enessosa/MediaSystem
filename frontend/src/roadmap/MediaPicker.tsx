import { CheckIcon, ImageIcon, PlusIcon, SearchIcon, SidebarCollapseIcon } from '@primer/octicons-react'
import { IconButton, SegmentedControl, Select, Spinner, TextInput } from '@primer/react'
import { useState, type DragEvent, type FormEvent } from 'react'
import { Link } from 'react-router'
import { describeError } from '../api/client'
import {
  AVAILABLE_TYPES_PATH,
  mediaKey,
  MEDIA_TYPES,
  searchPath,
  STATUSES,
  type MediaItem,
  type MediaType,
  type SearchResult,
  type Status,
  type UserEntry,
} from '../api/media'
import StatusLabel from '../components/StatusLabel'
import { useApi } from '../hooks/useApi'
import { useI18n } from '../i18n/useI18n'
import styles from './Roadmap.module.css'

export const ENTRY_DRAG_TYPE = 'application/x-mediasystem-entry'
export const SEARCH_DRAG_TYPE = 'application/x-mediasystem-search'

interface MediaPickerProps {
  /** Einträge der eigenen Liste, die auf diese Roadmap dürfen. */
  entries: UserEntry[]
  /** Eintrags-IDs, die schon auf dem Canvas liegen. */
  placed: Set<number>
  /** Kategorie-Roadmap: Suche und Liste nur für diesen Typ. null = Übersicht. */
  mediaType: MediaType | null
  /** Titel des ausgewählten Mediums, hinter das neue Karten gehängt werden. */
  appendAfter: string | null
  onAddEntry: (entry: UserEntry) => void
  /** Neues Medium aus der Suche: landet als "geplant" in der Liste und auf der Roadmap. */
  onAddResult: (item: MediaItem) => Promise<void>
  onFocus: (entryId: number) => void
  onClose: () => void
}

type Tab = 'search' | 'list'

const STATUS_ORDER: Record<Status, number> = { PLANNED: 0, WATCHING: 1, COMPLETED: 2, DROPPED: 3 }

function Cover({ url }: { url: string | null }) {
  return url ? (
    <img className={styles.pickerCover} src={url} alt="" loading="lazy" draggable={false} />
  ) : (
    <span className={`${styles.pickerCover} ${styles.pickerCoverPlaceholder}`} aria-hidden="true">
      <ImageIcon size={16} />
    </span>
  )
}

function MediaPicker(props: MediaPickerProps) {
  const { appendAfter, onClose } = props
  const { t } = useI18n()
  const [tab, setTab] = useState<Tab>('search')

  return (
    <aside className={styles.picker} aria-label={t.roadmap.pickerTitle}>
      <div className={styles.pickerHeader}>
        <h2 className={styles.pickerTitle}>{t.roadmap.pickerTitle}</h2>
        <IconButton icon={SidebarCollapseIcon} size="small" variant="invisible" aria-label={t.roadmap.hidePicker} onClick={onClose} />
      </div>
      <div className={styles.pickerTabs}>
        <SegmentedControl aria-label={t.roadmap.pickerSource} size="small" fullWidth onChange={(i) => setTab(i === 0 ? 'search' : 'list')}>
          <SegmentedControl.Button selected={tab === 'search'} leadingIcon={SearchIcon}>
            {t.roadmap.tabSearch}
          </SegmentedControl.Button>
          <SegmentedControl.Button selected={tab === 'list'}>{t.roadmap.tabList}</SegmentedControl.Button>
        </SegmentedControl>
      </div>
      {tab === 'search' ? <SearchPanel {...props} /> : <ListPanel {...props} />}
      <p className={styles.pickerFooterHint}>{appendAfter ? t.roadmap.appendAfter(appendAfter) : t.roadmap.pickerHint}</p>
    </aside>
  )
}

/** Neue Medien über die Provider suchen – das eigentliche Ziel der Roadmap sind ja noch offene Medien. */
function SearchPanel({ entries, placed, mediaType, onAddEntry, onAddResult, onFocus }: MediaPickerProps) {
  const { t } = useI18n()
  const [input, setInput] = useState('')
  const [query, setQuery] = useState('')
  const [typeFilter, setTypeFilter] = useState<MediaType | ''>('')
  const [pending, setPending] = useState<Set<string>>(new Set())
  const [failed, setFailed] = useState<{ key: string; error: unknown } | null>(null)
  const { data: availableTypes } = useApi<MediaType[]>(mediaType ? null : AVAILABLE_TYPES_PATH)

  const types = mediaType ? [mediaType] : typeFilter ? [typeFilter] : []
  const { data, error, isLoading } = useApi<SearchResult>(query ? searchPath(query, types) : null)
  const results = data?.items

  // Suchergebnisse, die schon in der Liste sind, über den natürlichen Schlüssel zuordnen.
  const listed = new Map<string, UserEntry>()
  for (const entry of entries) {
    const { sourceType, externalId, mediaType: type } = entry.mediaItem
    if (externalId !== null) listed.set(mediaKey(sourceType, externalId, type), entry)
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    setQuery(input.trim())
  }

  async function add(item: MediaItem, key: string) {
    setFailed(null)
    setPending((p) => new Set(p).add(key))
    try {
      await onAddResult(item)
    } catch (err) {
      setFailed({ key, error: err })
    } finally {
      setPending((p) => {
        const next = new Set(p)
        next.delete(key)
        return next
      })
    }
  }

  return (
    <>
      <form className={styles.pickerFilters} role="search" onSubmit={submit}>
        <TextInput
          leadingVisual={SearchIcon}
          placeholder={mediaType ? t.roadmap.searchTypePlaceholder(t.mediaTypes[mediaType]) : t.search.placeholder}
          aria-label={t.search.label}
          value={input}
          onChange={(event) => setInput(event.target.value)}
          block
          size="small"
        />
        {!mediaType && (
          <Select
            size="small"
            aria-label={t.search.mediaType}
            value={typeFilter}
            onChange={(event) => setTypeFilter(event.target.value as MediaType | '')}
            block
          >
            <Select.Option value="">{t.myList.allMediaTypes}</Select.Option>
            {MEDIA_TYPES.filter((type) => !availableTypes || availableTypes.includes(type)).map((type) => (
              <Select.Option key={type} value={type}>
                {t.mediaTypes[type]}
              </Select.Option>
            ))}
          </Select>
        )}
      </form>

      {!query && <div className={styles.pickerEmpty}>{t.roadmap.searchIntro}</div>}
      {isLoading && (
        <div className={styles.pickerEmpty}>
          <Spinner size="small" srText={t.common.loading} />
        </div>
      )}
      {error !== null && <div className={`${styles.pickerEmpty} ${styles.pickerError}`}>{describeError(error, t)}</div>}
      {results && results.length === 0 && <div className={styles.pickerEmpty}>{t.roadmap.noResults}</div>}
      {results && results.length > 0 && (
        <ul className={styles.pickerList} aria-label={t.roadmap.searchResults}>
          {results.map((item, index) => {
            const key = item.externalId ? mediaKey(item.sourceType, item.externalId, item.mediaType) : `manual-${index}`
            const entry = item.externalId ? listed.get(key) : undefined
            const isPlaced = entry !== undefined && placed.has(entry.id)
            const isPending = pending.has(key)
            return (
              <li
                key={key}
                className={`${styles.pickerItem} ${isPlaced ? styles.pickerItemPlaced : ''}`}
                draggable={!isPlaced && !isPending}
                onDragStart={(event: DragEvent) => {
                  event.dataTransfer.setData(SEARCH_DRAG_TYPE, JSON.stringify(item))
                  event.dataTransfer.effectAllowed = 'copy'
                }}
                title={isPlaced ? t.roadmap.alreadyPlaced : t.roadmap.dragHint}
              >
                <Cover url={item.coverUrl} />
                <span className={styles.pickerText}>
                  <span className={styles.pickerItemTitle}>{item.title}</span>
                  <span className={styles.pickerItemMeta}>
                    <span>{[t.mediaTypes[item.mediaType], item.releaseYear].filter(Boolean).join(' · ')}</span>
                    {entry && <StatusLabel status={entry.status} />}
                  </span>
                  {failed?.key === key && <span className={styles.pickerError}>{describeError(failed.error, t)}</span>}
                </span>
                {isPending ? (
                  <Spinner size="small" srText={t.roadmap.adding} />
                ) : isPlaced ? (
                  <IconButton
                    icon={CheckIcon}
                    size="small"
                    variant="invisible"
                    aria-label={t.roadmap.showOnCanvas(item.title)}
                    onClick={() => onFocus(entry.id)}
                  />
                ) : (
                  <IconButton
                    icon={PlusIcon}
                    size="small"
                    aria-label={t.roadmap.addToRoadmap(item.title)}
                    onClick={() => (entry ? onAddEntry(entry) : add(item, key))}
                  />
                )}
              </li>
            )
          })}
        </ul>
      )}
    </>
  )
}

/** Medien aus der eigenen Liste. */
function ListPanel({ entries, placed, mediaType, onAddEntry, onFocus }: MediaPickerProps) {
  const { t } = useI18n()
  const [query, setQuery] = useState('')
  const [status, setStatus] = useState<Status | ''>('')
  const [hidePlaced, setHidePlaced] = useState(false)

  const needle = query.trim().toLowerCase()
  const visible = entries
    .filter((e) => status === '' || e.status === status)
    .filter((e) => !hidePlaced || !placed.has(e.id))
    .filter(
      ({ mediaItem }) =>
        needle === '' ||
        mediaItem.title.toLowerCase().includes(needle) ||
        mediaItem.creator?.toLowerCase().includes(needle),
    )
    .sort((a, b) => STATUS_ORDER[a.status] - STATUS_ORDER[b.status] || a.mediaItem.title.localeCompare(b.mediaItem.title))

  return (
    <>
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
      </div>

      {entries.length === 0 ? (
        <div className={styles.pickerEmpty}>
          <p>{t.roadmap.pickerEmpty}</p>
          <Link to="/search">{t.myList.toSearch}</Link>
        </div>
      ) : visible.length === 0 ? (
        <div className={styles.pickerEmpty}>{t.myList.noMatches}</div>
      ) : (
        <ul className={styles.pickerList} aria-label={t.roadmap.tabList}>
          {visible.map((entry) => {
            const isPlaced = placed.has(entry.id)
            return (
              <li
                key={entry.id}
                className={`${styles.pickerItem} ${isPlaced ? styles.pickerItemPlaced : ''}`}
                draggable={!isPlaced}
                onDragStart={(event: DragEvent) => {
                  event.dataTransfer.setData(ENTRY_DRAG_TYPE, String(entry.id))
                  event.dataTransfer.effectAllowed = 'copy'
                }}
                title={isPlaced ? t.roadmap.alreadyPlaced : t.roadmap.dragHint}
              >
                <Cover url={entry.mediaItem.coverUrl} />
                <span className={styles.pickerText}>
                  <span className={styles.pickerItemTitle}>{entry.mediaItem.title}</span>
                  <span className={styles.pickerItemMeta}>
                    {!mediaType && <span>{t.mediaTypes[entry.mediaItem.mediaType]}</span>}
                    <StatusLabel status={entry.status} />
                  </span>
                </span>
                {isPlaced ? (
                  <IconButton
                    icon={CheckIcon}
                    size="small"
                    variant="invisible"
                    aria-label={t.roadmap.showOnCanvas(entry.mediaItem.title)}
                    onClick={() => onFocus(entry.id)}
                  />
                ) : (
                  <IconButton
                    icon={PlusIcon}
                    size="small"
                    aria-label={t.roadmap.addToRoadmap(entry.mediaItem.title)}
                    onClick={() => onAddEntry(entry)}
                  />
                )}
              </li>
            )
          })}
        </ul>
      )}
    </>
  )
}

export default MediaPicker
