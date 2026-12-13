import { Handle, Position } from '@xyflow/react'
import styles from './Roadmap.module.css'

const SIDES = [
  { id: 'top', position: Position.Top },
  { id: 'right', position: Position.Right },
  { id: 'bottom', position: Position.Bottom },
  { id: 'left', position: Position.Left },
] as const

/**
 * Anfasser an allen vier Seiten wie im Obsidian-Canvas. Alle sind "source"; mit ConnectionMode.Loose
 * lässt sich trotzdem jeder mit jedem verbinden, die Richtung ergibt sich aus der Zieh-Richtung.
 */
function ConnectionHandles() {
  return (
    <>
      {SIDES.map((side) => (
        <Handle key={side.id} id={side.id} type="source" position={side.position} className={styles.handle} />
      ))}
    </>
  )
}

export default ConnectionHandles
