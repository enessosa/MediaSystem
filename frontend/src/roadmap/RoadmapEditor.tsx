import {
  AppsIcon,
  NoteIcon,
  QuestionIcon,
  RedoIcon,
  ScreenFullIcon,
  ScreenNormalIcon,
  SidebarExpandIcon,
  TrashIcon,
  UndoIcon,
  WorkflowIcon,
} from '@primer/octicons-react'
import { Button, Dialog, IconButton, ProgressBar, useConfirm } from '@primer/react'
import {
  applyEdgeChanges,
  applyNodeChanges,
  Background,
  BackgroundVariant,
  ConnectionMode,
  Controls,
  MarkerType,
  MiniMap,
  Panel,
  ReactFlow,
  useReactFlow,
  type Connection,
  type EdgeChange,
  type FinalConnectionState,
  type NodeChange,
  type Viewport,
} from '@xyflow/react'
import '@xyflow/react/dist/style.css'
import { useCallback, useEffect, useMemo, useRef, useState, type DragEvent, type MouseEvent as ReactMouseEvent } from 'react'
import { useNavigate } from 'react-router'
import { apiFetch, ApiError } from '../api/client'
import { addToList, ENTRIES_PATH, mediaKey, type MediaItem, type UserEntry } from '../api/media'
import { saveRoadmap, type RoadmapDocument, type RoadmapScope } from '../api/roadmaps'
import { useI18n } from '../i18n/useI18n'
import MediaNode from './MediaNode'
import MediaPicker, { ENTRY_DRAG_TYPE, SEARCH_DRAG_TYPE } from './MediaPicker'
import {
  arrange,
  computeSteps,
  fromDocument,
  GRID_SIZE,
  isMediaNode,
  MEDIA_CARD_HEIGHT,
  MEDIA_CARD_WIDTH,
  newId,
  NOTE_DEFAULT_HEIGHT,
  NOTE_DEFAULT_WIDTH,
  toDocument,
  type MediaFlowNode,
  type NoteFlowNode,
  type NoteNodeData,
  type RoadmapEdge,
  type RoadmapNode,
} from './model'
import NoteNode from './NoteNode'
import { RoadmapContext, type RoadmapContextValue } from './roadmapContext'
import RoadmapEdgeView from './RoadmapEdgeView'
import styles from './Roadmap.module.css'

const nodeTypes = { media: MediaNode, note: NoteNode }
const edgeTypes = { roadmap: RoadmapEdgeView }

const HISTORY_LIMIT = 100
// Oben Platz für die Werkzeugleiste lassen, damit sie beim Einpassen keine Karte verdeckt.
const FIT_PADDING = { top: '120px', right: '48px', bottom: '48px', left: '48px' } as const
const SAVE_DELAY_MS = 800

interface Snapshot {
  nodes: RoadmapNode[]
  edges: RoadmapEdge[]
}

interface EditorState extends Snapshot {
  past: Snapshot[]
  future: Snapshot[]
}

/** Beim Wiederherstellen keine alte Auswahl oder Drag-Zustände mitnehmen. */
function clean({ nodes, edges }: Snapshot): Snapshot {
  return {
    nodes: nodes.map((n) => ({ ...n, selected: false, dragging: false })),
    edges: edges.map((e) => ({ ...e, selected: false })),
  }
}

function viewportKey(scope: RoadmapScope): string {
  return `roadmap-viewport:${scope}`
}

function loadViewport(scope: RoadmapScope): Viewport | undefined {
  try {
    const raw = localStorage.getItem(viewportKey(scope))
    return raw ? (JSON.parse(raw) as Viewport) : undefined
  } catch {
    return undefined
  }
}

function isTyping(target: EventTarget | null): boolean {
  return target instanceof HTMLElement && (target.isContentEditable || ['INPUT', 'TEXTAREA', 'SELECT'].includes(target.tagName))
}

interface RoadmapEditorProps {
  scope: RoadmapScope
  initial: Partial<RoadmapDocument>
  /** Einträge, die auf diese Roadmap dürfen (bei Kategorien nur der passende Typ). */
  entries: UserEntry[]
}

function RoadmapEditor({ scope, initial, entries }: RoadmapEditorProps) {
  const { t } = useI18n()
  const navigate = useNavigate()
  const confirm = useConfirm()
  const flow = useReactFlow<RoadmapNode, RoadmapEdge>()
  const wrapperRef = useRef<HTMLDivElement>(null)

  const [state, setState] = useState<EditorState>(() => ({ ...fromDocument(initial), past: [], future: [] }))
  const { nodes, edges } = state
  const [editingEdgeId, setEditingEdgeId] = useState<string | null>(null)
  const [pickerOpen, setPickerOpen] = useState(() => window.matchMedia('(min-width: 768px)').matches)
  const [snapToGrid, setSnapToGrid] = useState(() => localStorage.getItem('roadmap-snap') === '1')
  const [fullscreen, setFullscreen] = useState(false)
  const [helpOpen, setHelpOpen] = useState(false)
  const [dropFailed, setDropFailed] = useState(false)
  const [initialViewport] = useState(() => loadViewport(scope))

  // ---------- Änderungen und Verlauf ----------

  /** Wendet eine Änderung an; mit record=true lässt sie sich rückgängig machen. */
  const update = useCallback((change: (current: Snapshot) => Snapshot, record = true) => {
    setState((s) => {
      const next = change(s)
      if (next.nodes === s.nodes && next.edges === s.edges) return s
      if (!record) return { ...s, nodes: next.nodes, edges: next.edges }
      return {
        nodes: next.nodes,
        edges: next.edges,
        past: [...s.past, { nodes: s.nodes, edges: s.edges }].slice(-HISTORY_LIMIT),
        future: [],
      }
    })
  }, [])

  const checkpoint = useCallback(() => {
    setState((s) => ({
      ...s,
      past: [...s.past, { nodes: s.nodes, edges: s.edges }].slice(-HISTORY_LIMIT),
      future: [],
    }))
  }, [])

  const undo = useCallback(() => {
    setState((s) => {
      const previous = s.past.at(-1)
      if (!previous) return s
      return {
        ...clean(previous),
        past: s.past.slice(0, -1),
        future: [{ nodes: s.nodes, edges: s.edges }, ...s.future],
      }
    })
  }, [])

  const redo = useCallback(() => {
    setState((s) => {
      const [next, ...rest] = s.future
      if (!next) return s
      return { ...clean(next), past: [...s.past, { nodes: s.nodes, edges: s.edges }], future: rest }
    })
  }, [])

  const onNodesChange = useCallback(
    (changes: NodeChange<RoadmapNode>[]) => {
      // Löschen per Taste wird in onBeforeDelete einmal für Knoten und Kanten zusammen gemerkt.
      update((s) => {
        const nextNodes = applyNodeChanges(changes, s.nodes)
        if (!changes.some((c) => c.type === 'remove')) return { nodes: nextNodes, edges: s.edges }
        const ids = new Set(nextNodes.map((n) => n.id))
        return { nodes: nextNodes, edges: s.edges.filter((e) => ids.has(e.source) && ids.has(e.target)) }
      }, false)
    },
    [update],
  )

  const onEdgesChange = useCallback(
    (changes: EdgeChange<RoadmapEdge>[]) => {
      update((s) => ({ nodes: s.nodes, edges: applyEdgeChanges(changes, s.edges) }), false)
    },
    [update],
  )

  const connect = useCallback(
    (connection: Connection) => {
      if (connection.source === connection.target) return
      update((s) => {
        const exists = s.edges.some(
          (e) =>
            (e.source === connection.source && e.target === connection.target) ||
            (e.source === connection.target && e.target === connection.source),
        )
        if (exists) return s
        const edge: RoadmapEdge = {
          id: newId('e'),
          type: 'roadmap',
          source: connection.source,
          target: connection.target,
          sourceHandle: connection.sourceHandle,
          targetHandle: connection.targetHandle,
          data: { label: '' },
        }
        return { nodes: s.nodes, edges: [...s.edges, edge] }
      })
    },
    [update],
  )

  const updateNote = useCallback(
    (id: string, patch: Partial<NoteNodeData>, record = true) => {
      update(
        (s) => ({
          nodes: s.nodes.map((n) => (n.id === id && n.type === 'note' ? { ...n, data: { ...n.data, ...patch } } : n)),
          edges: s.edges,
        }),
        record,
      )
    },
    [update],
  )

  const removeElements = useCallback(
    (nodeIds: string[], edgeIds: string[]) => {
      const nodeSet = new Set(nodeIds)
      const edgeSet = new Set(edgeIds)
      update((s) => ({
        nodes: s.nodes.filter((n) => !nodeSet.has(n.id)),
        edges: s.edges.filter((e) => !edgeSet.has(e.id) && !nodeSet.has(e.source) && !nodeSet.has(e.target)),
      }))
    },
    [update],
  )

  const updateEdgeLabel = useCallback(
    (id: string, label: string) => {
      update((s) => ({ nodes: s.nodes, edges: s.edges.map((e) => (e.id === id ? { ...e, data: { label } } : e)) }))
    },
    [update],
  )

  const reverseEdge = useCallback(
    (id: string) => {
      update((s) => ({
        nodes: s.nodes,
        edges: s.edges.map((e) =>
          e.id === id
            ? { ...e, source: e.target, target: e.source, sourceHandle: e.targetHandle, targetHandle: e.sourceHandle }
            : e,
        ),
      }))
    },
    [update],
  )

  // ---------- Hinzufügen ----------

  // Über die Suche neu angelegte Einträge, bis die Liste das nächste Mal geladen wird.
  const [createdEntries, setCreatedEntries] = useState<UserEntry[]>([])
  const allEntries = useMemo(
    () => [...entries, ...createdEntries.filter((c) => !entries.some((e) => e.id === c.id))],
    [createdEntries, entries],
  )
  const entriesById = useMemo(() => new Map(allEntries.map((e) => [e.id, e])), [allEntries])
  const placedEntries = useMemo(() => new Set(nodes.filter(isMediaNode).map((n) => n.data.entryId)), [nodes])
  const selectedNodes = nodes.filter((n) => n.selected)
  const selectedEdges = edges.filter((e) => e.selected)
  const appendTarget = selectedNodes.length === 1 && isMediaNode(selectedNodes[0]) ? selectedNodes[0] : null

  /** Mitte des sichtbaren Bereichs in Canvas-Koordinaten. */
  const viewportCenter = useCallback(() => {
    const rect = wrapperRef.current?.getBoundingClientRect()
    if (!rect) return { x: 0, y: 0 }
    return flow.screenToFlowPosition({ x: rect.left + rect.width / 2, y: rect.top + rect.height / 2 })
  }, [flow])

  /** Verschiebt eine Position so lange, bis sie keine andere Karte genau überdeckt. */
  const freeSpot = useCallback((position: { x: number; y: number }, taken: RoadmapNode[]) => {
    const spot = { ...position }
    while (taken.some((n) => Math.abs(n.position.x - spot.x) < 24 && Math.abs(n.position.y - spot.y) < 24)) {
      spot.x += 32
      spot.y += 32
    }
    return spot
  }, [])

  const addEntry = useCallback(
    (entry: UserEntry, dropPosition?: { x: number; y: number }) => {
      if (placedEntries.has(entry.id)) return
      const id = newId('m')
      update((s) => {
        let position = dropPosition
        let edge: RoadmapEdge | null = null
        const after = dropPosition ? null : appendTarget
        if (after) {
          // Hinter das ausgewählte Medium hängen: rechts daneben, mit Pfeil.
          const right = { x: after.position.x + MEDIA_CARD_WIDTH + 96, y: after.position.y }
          const blocked = (y: number) =>
            s.nodes.some((n) => Math.abs(n.position.x - right.x) < MEDIA_CARD_WIDTH && Math.abs(n.position.y - y) < MEDIA_CARD_HEIGHT)
          while (blocked(right.y)) right.y += MEDIA_CARD_HEIGHT + 48
          position = right
          edge = {
            id: newId('e'),
            type: 'roadmap',
            source: after.id,
            target: id,
            sourceHandle: 'right',
            targetHandle: 'left',
            data: { label: '' },
          }
        }
        if (!position) {
          const center = viewportCenter()
          position = freeSpot({ x: center.x - MEDIA_CARD_WIDTH / 2, y: center.y - MEDIA_CARD_HEIGHT / 2 }, s.nodes)
        }
        const node: MediaFlowNode = {
          id,
          type: 'media',
          position,
          selected: true,
          data: {
            entryId: entry.id,
            title: entry.mediaItem.title,
            coverUrl: entry.mediaItem.coverUrl,
            mediaType: entry.mediaItem.mediaType,
          },
        }
        return {
          nodes: [...s.nodes.map((n) => (n.selected ? { ...n, selected: false } : n)), node],
          edges: edge ? [...s.edges, edge] : s.edges,
        }
      })
    },
    [appendTarget, freeSpot, placedEntries, update, viewportCenter],
  )

  const addNote = useCallback(
    (position?: { x: number; y: number }, connectFrom?: { nodeId: string; handleId: string | null }) => {
      const id = newId('n')
      update((s) => {
        let spot = position
        if (!spot) {
          const center = viewportCenter()
          spot = freeSpot({ x: center.x - NOTE_DEFAULT_WIDTH / 2, y: center.y - NOTE_DEFAULT_HEIGHT / 2 }, s.nodes)
        }
        const note: NoteFlowNode = {
          id,
          type: 'note',
          position: spot,
          width: NOTE_DEFAULT_WIDTH,
          height: NOTE_DEFAULT_HEIGHT,
          selected: true,
          data: { text: '', color: 'default', autoEdit: true },
        }
        const edge: RoadmapEdge | null = connectFrom
          ? {
              id: newId('e'),
              type: 'roadmap',
              source: connectFrom.nodeId,
              target: id,
              sourceHandle: connectFrom.handleId,
              targetHandle: null,
              data: { label: '' },
            }
          : null
        return {
          nodes: [...s.nodes.map((n) => (n.selected ? { ...n, selected: false } : n)), note],
          edges: edge ? [...s.edges, edge] : s.edges,
        }
      })
    },
    [freeSpot, update, viewportCenter],
  )

  /** Verbindung ins Leere gezogen → dort eine angeheftete Notiz anlegen (wie im Obsidian-Canvas). */
  const onConnectEnd = useCallback(
    (event: MouseEvent | TouchEvent, connectionState: FinalConnectionState) => {
      if (connectionState.isValid || connectionState.toNode || !connectionState.fromNode) return
      const target = event.target
      if (!(target instanceof Element) || !target.classList.contains('react-flow__pane')) return
      const point = 'changedTouches' in event ? event.changedTouches[0] : event
      const position = flow.screenToFlowPosition({ x: point.clientX, y: point.clientY })
      addNote(
        { x: position.x - NOTE_DEFAULT_WIDTH / 2, y: position.y - NOTE_DEFAULT_HEIGHT / 2 },
        { nodeId: connectionState.fromNode.id, handleId: connectionState.fromHandle?.id ?? null },
      )
    },
    [addNote, flow],
  )

  /**
   * Neues Medium aus der Suche: erst als "geplant" in die eigene Liste (falls noch nicht drin),
   * dann auf die Roadmap. So erscheint alles auf der Roadmap automatisch auch in der Liste.
   */
  async function addSearchResult(item: MediaItem, dropPosition?: { x: number; y: number }) {
    const isSameMedia = ({ mediaItem }: UserEntry) =>
      mediaItem.externalId !== null &&
      item.externalId !== null &&
      mediaKey(mediaItem.sourceType, mediaItem.externalId, mediaItem.mediaType) ===
        mediaKey(item.sourceType, item.externalId, item.mediaType)
    const known = allEntries.find(isSameMedia)
    let entry = known
    if (!entry) {
      try {
        entry = await addToList(item)
      } catch (err) {
        // Schon in der Liste (z. B. in einem anderen Tab hinzugefügt): vorhandenen Eintrag nehmen.
        if (!(err instanceof ApiError && err.status === 409) || !item.externalId) throw err
        const fresh = await apiFetch<UserEntry[]>(ENTRIES_PATH)
        entry = fresh.find(isSameMedia)
        if (!entry) throw err
      }
      const created = entry
      setCreatedEntries((list) => [...list, created])
    }
    addEntry(entry, dropPosition)
    closePickerOnPhone()
  }

  function closePickerOnPhone() {
    // Auf dem Handy liegt die Liste über dem Canvas: danach den Canvas zeigen.
    if (window.matchMedia('(max-width: 767px)').matches) setPickerOpen(false)
  }

  function onDragOver(event: DragEvent) {
    const types = event.dataTransfer.types
    if (!types.includes(ENTRY_DRAG_TYPE) && !types.includes(SEARCH_DRAG_TYPE)) return
    event.preventDefault()
    event.dataTransfer.dropEffect = 'copy'
  }

  function onDrop(event: DragEvent) {
    const flowPosition = flow.screenToFlowPosition({ x: event.clientX, y: event.clientY })
    const position = { x: flowPosition.x - MEDIA_CARD_WIDTH / 2, y: flowPosition.y - 40 }
    const searchPayload = event.dataTransfer.getData(SEARCH_DRAG_TYPE)
    if (searchPayload) {
      event.preventDefault()
      addSearchResult(JSON.parse(searchPayload) as MediaItem, position).catch(() => setDropFailed(true))
      return
    }
    const entry = entriesById.get(Number(event.dataTransfer.getData(ENTRY_DRAG_TYPE)))
    if (!entry) return
    event.preventDefault()
    addEntry(entry, position)
  }

  function onDoubleClick(event: ReactMouseEvent) {
    if (!(event.target instanceof Element) || !event.target.classList.contains('react-flow__pane')) return
    const position = flow.screenToFlowPosition({ x: event.clientX, y: event.clientY })
    addNote({ x: position.x - NOTE_DEFAULT_WIDTH / 2, y: position.y - 24 })
  }

  const focusEntry = useCallback(
    (entryId: number) => {
      const node = nodes.find((n) => isMediaNode(n) && n.data.entryId === entryId)
      if (!node) return
      update((s) => ({ nodes: s.nodes.map((n) => ({ ...n, selected: n.id === node.id })), edges: s.edges }), false)
      flow.setCenter(node.position.x + MEDIA_CARD_WIDTH / 2, node.position.y + MEDIA_CARD_HEIGHT / 2, {
        zoom: Math.max(flow.getZoom(), 0.9),
        duration: 400,
      })
    },
    [flow, nodes, update],
  )

  function runArrange() {
    update((s) => ({ nodes: arrange(s.nodes, s.edges), edges: s.edges }))
    // Erst nach dem Rendern der neuen Positionen einpassen.
    requestAnimationFrame(() => flow.fitView({ duration: 400, padding: FIT_PADDING, maxZoom: 1 }))
  }

  async function clearAll() {
    const confirmed = await confirm({
      title: t.roadmap.clearTitle,
      content: t.roadmap.clearContent,
      confirmButtonContent: t.roadmap.clear,
      confirmButtonType: 'danger',
      cancelButtonContent: t.common.cancel,
    })
    if (confirmed) update(() => ({ nodes: [], edges: [] }))
  }

  // ---------- Tastatur ----------

  useEffect(() => {
    function onKeyDown(event: KeyboardEvent) {
      if (isTyping(event.target)) return
      // Kein Kürzel, solange ein Dialog (Hilfe, Bestätigung) offen ist.
      if (document.querySelector('[role="dialog"], [role="alertdialog"]')) return
      const mod = event.ctrlKey || event.metaKey
      const key = event.key.toLowerCase()
      if (mod && key === 'z' && !event.shiftKey) {
        event.preventDefault()
        undo()
      } else if (mod && (key === 'y' || (key === 'z' && event.shiftKey))) {
        event.preventDefault()
        redo()
      } else if (mod && key === 'a') {
        event.preventDefault()
        update((s) => ({ nodes: s.nodes.map((n) => ({ ...n, selected: true })), edges: s.edges }), false)
      } else if (event.key === 'Escape') {
        if (fullscreen) setFullscreen(false)
        update(
          (s) => ({
            nodes: s.nodes.map((n) => (n.selected ? { ...n, selected: false } : n)),
            edges: s.edges.map((e) => (e.selected ? { ...e, selected: false } : e)),
          }),
          false,
        )
      } else if (!mod && key === 'n') {
        event.preventDefault()
        addNote()
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [addNote, fullscreen, redo, undo, update])

  // ---------- Speichern ----------

  const docJson = useMemo(() => JSON.stringify(toDocument(nodes, edges)), [nodes, edges])
  const [savedJson, setSavedJson] = useState(() => JSON.stringify(toDocument(state.nodes, state.edges)))
  const [saving, setSaving] = useState(false)
  const [saveFailed, setSaveFailed] = useState(false)
  const [retryToken, setRetryToken] = useState(0)
  const dirty = docJson !== savedJson
  // Speichervorgänge nacheinander, damit ein langsamer alter nie einen neueren überschreibt.
  const saveQueue = useRef<Promise<void>>(Promise.resolve())
  const latest = useRef({ docJson, dirty })

  const persist = useCallback(
    (json: string) => {
      setSaving(true)
      saveQueue.current = saveQueue.current
        .then(() => saveRoadmap(scope, JSON.parse(json) as RoadmapDocument))
        .then(
          () => {
            setSavedJson(json)
            setSaveFailed(false)
          },
          () => setSaveFailed(true),
        )
        .finally(() => setSaving(false))
    },
    [scope],
  )

  useEffect(() => {
    latest.current = { docJson, dirty }
  }, [docJson, dirty])

  useEffect(() => {
    if (!dirty) return
    const timer = setTimeout(() => persist(docJson), SAVE_DELAY_MS)
    return () => clearTimeout(timer)
  }, [dirty, docJson, persist, retryToken])

  // Beim Wechsel der Roadmap oder Seite den letzten Stand sofort speichern.
  useEffect(
    () => () => {
      if (latest.current.dirty) void saveRoadmap(scope, JSON.parse(latest.current.docJson) as RoadmapDocument).catch(() => {})
    },
    [scope],
  )

  useEffect(() => {
    if (!dirty) return
    const warn = (event: BeforeUnloadEvent) => event.preventDefault()
    window.addEventListener('beforeunload', warn)
    return () => window.removeEventListener('beforeunload', warn)
  }, [dirty])

  // ---------- Darstellung ----------

  const mediaIds = useMemo(() => new Set(nodes.filter(isMediaNode).map((n) => n.id)), [nodes])
  const steps = useMemo(() => computeSteps(nodes, edges), [nodes, edges])
  const displayEdges = useMemo(
    () =>
      edges.map((e) => ({
        ...e,
        markerEnd: {
          type: MarkerType.ArrowClosed,
          width: 18,
          height: 18,
          color: e.selected ? 'var(--fgColor-accent)' : 'var(--fgColor-muted)',
        },
      })),
    [edges],
  )

  const mediaNodes = nodes.filter(isMediaNode)
  const completedCount = mediaNodes.filter((n) => entriesById.get(n.data.entryId)?.status === 'COMPLETED').length

  const context = useMemo<RoadmapContextValue>(
    () => ({
      entries: entriesById,
      steps,
      mediaIds,
      selectedCount: selectedNodes.length + selectedEdges.length,
      editingEdgeId,
      setEditingEdgeId,
      checkpoint,
      updateNote,
      removeElements,
      updateEdgeLabel,
      reverseEdge,
      openEntry: (entryId: number) => navigate(`/entries/${entryId}`),
    }),
    [
      checkpoint,
      editingEdgeId,
      entriesById,
      mediaIds,
      navigate,
      removeElements,
      reverseEdge,
      selectedEdges.length,
      selectedNodes.length,
      steps,
      updateEdgeLabel,
      updateNote,
    ],
  )

  let saveStatus: string
  if (saveFailed) saveStatus = t.roadmap.saveFailed
  else if (saving) saveStatus = t.roadmap.saving
  else if (dirty) saveStatus = t.roadmap.unsaved
  else saveStatus = t.roadmap.saved

  return (
    <RoadmapContext.Provider value={context}>
      <div className={`${styles.frame} ${fullscreen ? styles.fullscreen : ''}`}>
        {pickerOpen && (
          <MediaPicker
            entries={allEntries}
            placed={placedEntries}
            appendAfter={appendTarget ? (entriesById.get(appendTarget.data.entryId)?.mediaItem.title ?? appendTarget.data.title) : null}
            mediaType={scope === 'ALL' ? null : scope}
            onAddEntry={(entry) => {
              addEntry(entry)
              closePickerOnPhone()
            }}
            onAddResult={(item) => addSearchResult(item)}
            onFocus={focusEntry}
            onClose={() => setPickerOpen(false)}
          />
        )}
        <div
          className={styles.canvas}
          ref={wrapperRef}
          onDragOver={onDragOver}
          onDrop={onDrop}
          onDoubleClick={onDoubleClick}
        >
          <ReactFlow<RoadmapNode, RoadmapEdge>
            nodes={nodes}
            edges={displayEdges}
            nodeTypes={nodeTypes}
            edgeTypes={edgeTypes}
            onNodesChange={onNodesChange}
            onEdgesChange={onEdgesChange}
            onConnect={connect}
            onConnectEnd={onConnectEnd}
            onBeforeDelete={async () => {
              checkpoint()
              return true
            }}
            onNodeDragStart={checkpoint}
            onSelectionDragStart={checkpoint}
            onEdgeDoubleClick={(_, edge) => setEditingEdgeId(edge.id)}
            onMoveEnd={(_, viewport) => localStorage.setItem(viewportKey(scope), JSON.stringify(viewport))}
            connectionMode={ConnectionMode.Loose}
            connectionRadius={32}
            connectionLineStyle={{ stroke: 'var(--fgColor-accent)', strokeWidth: 2 }}
            defaultViewport={initialViewport}
            fitView={!initialViewport}
            fitViewOptions={{ padding: FIT_PADDING, maxZoom: 1 }}
            minZoom={0.1}
            maxZoom={2}
            snapToGrid={snapToGrid}
            snapGrid={[GRID_SIZE, GRID_SIZE]}
            zoomOnDoubleClick={false}
            deleteKeyCode={['Backspace', 'Delete']}
            multiSelectionKeyCode={['Shift', 'Meta', 'Control']}
            colorMode="system"
            proOptions={{ hideAttribution: true }}
            aria-label={t.roadmap.canvasLabel}
          >
            <Background variant={BackgroundVariant.Dots} gap={GRID_SIZE} size={1.5} className={styles.background} />
            <Controls
              showInteractive={false}
              className={styles.controls}
              position="bottom-left"
              fitViewOptions={{ padding: FIT_PADDING, maxZoom: 1, duration: 300 }}
            />
            <MiniMap
              className={styles.minimap}
              pannable
              zoomable
              nodeBorderRadius={6}
              nodeClassName={(node) => (node.type === 'note' ? styles.minimapNote : styles.minimapMedia)}
            />

            <Panel position="top-left" className={styles.toolbar}>
              {!pickerOpen && (
                <IconButton
                  icon={SidebarExpandIcon}
                  size="small"
                  variant="invisible"
                  aria-label={t.roadmap.showPicker}
                  onClick={() => setPickerOpen(true)}
                />
              )}
              <Button size="small" leadingVisual={NoteIcon} onClick={() => addNote()}>
                {t.roadmap.addNote}
              </Button>
              <span className={styles.toolbarDivider} aria-hidden="true" />
              <IconButton icon={UndoIcon} size="small" variant="invisible" aria-label={t.roadmap.undo} onClick={undo} disabled={state.past.length === 0} />
              <IconButton icon={RedoIcon} size="small" variant="invisible" aria-label={t.roadmap.redo} onClick={redo} disabled={state.future.length === 0} />
              <span className={styles.toolbarDivider} aria-hidden="true" />
              <IconButton
                icon={WorkflowIcon}
                size="small"
                variant="invisible"
                aria-label={t.roadmap.arrange}
                onClick={runArrange}
                disabled={mediaNodes.length === 0}
              />
              <IconButton
                icon={AppsIcon}
                size="small"
                variant="invisible"
                aria-label={snapToGrid ? t.roadmap.snapOff : t.roadmap.snapOn}
                aria-pressed={snapToGrid}
                className={`${styles.desktopOnly} ${snapToGrid ? styles.toggleOn : ''}`}
                onClick={() => {
                  localStorage.setItem('roadmap-snap', snapToGrid ? '0' : '1')
                  setSnapToGrid(!snapToGrid)
                }}
              />
              <IconButton
                icon={fullscreen ? ScreenNormalIcon : ScreenFullIcon}
                size="small"
                variant="invisible"
                aria-label={fullscreen ? t.roadmap.exitFullscreen : t.roadmap.fullscreen}
                onClick={() => setFullscreen(!fullscreen)}
              />
              <IconButton icon={QuestionIcon} size="small" variant="invisible" aria-label={t.roadmap.help} onClick={() => setHelpOpen(true)} />
              <IconButton
                icon={TrashIcon}
                size="small"
                variant="invisible"
                aria-label={t.roadmap.clear}
                onClick={clearAll}
                disabled={nodes.length === 0}
              />
            </Panel>

            <Panel position="top-right" className={styles.statusPanel}>
              {mediaNodes.length > 0 && (
                <div className={styles.progress} title={t.roadmap.progress(completedCount, mediaNodes.length)}>
                  <span>{t.roadmap.progress(completedCount, mediaNodes.length)}</span>
                  <ProgressBar
                    progress={(completedCount / mediaNodes.length) * 100}
                    barSize="small"
                    aria-label={t.roadmap.progress(completedCount, mediaNodes.length)}
                    className={styles.progressBar}
                  />
                </div>
              )}
              <span className={`${styles.saveStatus} ${saveFailed ? styles.saveFailed : ''}`} role="status">
                {saveStatus}
              </span>
              {dropFailed && (
                <span className={styles.saveFailed} role="alert">
                  {t.roadmap.addFailed}{' '}
                  <Button size="small" variant="invisible" onClick={() => setDropFailed(false)}>
                    OK
                  </Button>
                </span>
              )}
              {saveFailed && (
                <Button size="small" variant="invisible" onClick={() => setRetryToken((n) => n + 1)}>
                  {t.common.retry}
                </Button>
              )}
            </Panel>

            {nodes.length === 0 && (
              <Panel position="top-center" className={styles.emptyHint}>
                <strong>{t.roadmap.emptyTitle}</strong>
                <span>{t.roadmap.emptyText}</span>
              </Panel>
            )}
          </ReactFlow>
        </div>
      </div>

      {helpOpen && (
        <Dialog title={t.roadmap.help} onClose={() => setHelpOpen(false)} width="medium">
          <dl className={styles.shortcuts}>
            {t.roadmap.shortcuts.map(([keys, description]) => (
              <div key={keys} className={styles.shortcutRow}>
                <dt>
                  <kbd>{keys}</kbd>
                </dt>
                <dd>{description}</dd>
              </div>
            ))}
          </dl>
        </Dialog>
      )}
    </RoadmapContext.Provider>
  )
}

export default RoadmapEditor
