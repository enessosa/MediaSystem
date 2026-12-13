import { SegmentedControl, Stack } from '@primer/react'
import { ReactFlowProvider } from '@xyflow/react'
import { useMemo } from 'react'
import { useNavigate, useParams } from 'react-router'
import { ENTRIES_PATH, MEDIA_TYPES, type UserEntryResponse } from '../api/media'
import { roadmapPath, type RoadmapDocument, type RoadmapScope } from '../api/roadmaps'
import ErrorBanner from '../components/ErrorBanner'
import Loading from '../components/Loading'
import PageTitle from '../components/PageTitle'
import { useApi } from '../hooks/useApi'
import { useI18n } from '../i18n/useI18n'
import RoadmapEditor from '../roadmap/RoadmapEditor'
import styles from '../roadmap/Roadmap.module.css'

const SCOPES: RoadmapScope[] = ['ALL', ...MEDIA_TYPES]

function RoadmapPage() {
  const { scope: scopeParam } = useParams()
  const navigate = useNavigate()
  const { t } = useI18n()
  const scope = SCOPES.find((s) => s.toLowerCase() === scopeParam?.toLowerCase()) ?? 'ALL'

  const entriesState = useApi<UserEntryResponse[]>(ENTRIES_PATH)
  const roadmapState = useApi<Partial<RoadmapDocument>>(roadmapPath(scope))
  const error = entriesState.error ?? roadmapState.error
  const entries = entriesState.data
  const roadmap = roadmapState.data
  // Stabil halten, sonst rendert der Canvas bei jedem Render alle Karten neu.
  const scopedEntries = useMemo(
    () => (entries && scope !== 'ALL' ? entries.filter((e) => e.mediaType === scope) : entries),
    [entries, scope],
  )

  function scopeLabel(s: RoadmapScope): string {
    return s === 'ALL' ? t.roadmap.overview : t.mediaTypes[s]
  }

  return (
    <Stack gap="normal">
      <PageTitle title={t.roadmap.title} description={t.roadmap.description} />

      <div className={styles.scopeBar}>
        <SegmentedControl
          aria-label={t.roadmap.chooseRoadmap}
          variant={{ narrow: 'dropdown', regular: 'default' }}
          onChange={(index) => navigate(SCOPES[index] === 'ALL' ? '/roadmap' : `/roadmap/${SCOPES[index].toLowerCase()}`)}
        >
          {SCOPES.map((s) => (
            <SegmentedControl.Button key={s} selected={s === scope}>
              {scopeLabel(s)}
            </SegmentedControl.Button>
          ))}
        </SegmentedControl>
        <div className={styles.legend} aria-hidden="true">
          <span className={styles.legendItem}>
            <span className={`${styles.legendLine} ${styles.legendArrow}`} />
            {t.roadmap.legendOrder}
          </span>
          <span className={styles.legendItem}>
            <span className={`${styles.legendLine} ${styles.legendDashed}`} />
            {t.roadmap.legendNote}
          </span>
        </div>
      </div>

      {error !== null && (
        <ErrorBanner
          error={error}
          onRetry={() => {
            entriesState.reload()
            roadmapState.reload()
          }}
        />
      )}
      {error === null && (!scopedEntries || !roadmap) && <Loading />}
      {scopedEntries && roadmap && (
        <ReactFlowProvider key={scope}>
          <RoadmapEditor
            scope={scope}
            initial={roadmap}
            entries={scopedEntries}
          />
        </ReactFlowProvider>
      )}
    </Stack>
  )
}

export default RoadmapPage
