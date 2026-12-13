import { expect, test, type Page } from '@playwright/test'
import { mockApi } from './mockApi'

// Endpunkt eines SVG-Pfads (letztes Koordinatenpaar) in Bildschirm-Koordinaten.
async function pathEnd(page: Page, edgeId: string) {
  return page.locator(`.react-flow__edge[data-id="${edgeId}"] path.react-flow__edge-path`).evaluate((el) => {
    const path = el as SVGPathElement
    const point = path.getPointAtLength(path.getTotalLength())
    const matrix = path.getScreenCTM()!
    return { x: point.x * matrix.a + point.y * matrix.c + matrix.e, y: point.x * matrix.b + point.y * matrix.d + matrix.f }
  })
}

async function box(page: Page, nodeId: string) {
  const rect = await page.locator(`.react-flow__node[data-id="${nodeId}"]`).boundingBox()
  expect(rect).not.toBeNull()
  return rect!
}

test.describe('roadmap edges', () => {
  test.use({ viewport: { width: 1280, height: 900 } })

  test('the arrow follows the card to the side facing the other card', async ({ page }) => {
    await mockApi(page)
    await page.goto('/roadmap')
    await expect(page.locator('.react-flow__edge')).toHaveCount(2)

    // Ausgangslage: m3 rechts neben m1, Pfeil endet am linken Rand von m3.
    let m3 = await box(page, 'm3')
    let end = await pathEnd(page, 'e1')
    expect(Math.abs(end.x - m3.x)).toBeLessThan(8)
    expect(Math.abs(end.y - (m3.y + m3.height / 2))).toBeLessThan(4)

    // m3 unter die Notiz unter m1 ziehen.
    const m1 = await box(page, 'm1')
    const n1 = await box(page, 'n1')
    const grabX = m3.x + m3.width / 2
    const grabY = m3.y + 20
    const dropX = m1.x + m1.width / 2
    const dropY = n1.y + n1.height + 40 + 20
    await page.mouse.move(grabX, grabY)
    await page.mouse.down()
    await page.mouse.move(dropX, dropY, { steps: 15 })
    await page.mouse.up()

    m3 = await box(page, 'm3')
    expect(m3.y).toBeGreaterThan(m1.y + m1.height)
    end = await pathEnd(page, 'e1')
    // Spitze sitzt jetzt mittig knapp über dem oberen Rand von m3.
    expect(Math.abs(end.x - (m3.x + m3.width / 2))).toBeLessThan(4)
    expect(m3.y - end.y).toBeGreaterThanOrEqual(0)
    expect(m3.y - end.y).toBeLessThan(8)

    // Die gestrichelte Notiz-Verbindung hat keine Pfeilspitze.
    await expect(page.locator('.react-flow__edge[data-id="e2"] path.react-flow__edge-path')).not.toHaveAttribute(
      'marker-end',
      /.+/,
    )

    await page.screenshot({ path: process.env.SHOT_DIR ? `${process.env.SHOT_DIR}/edges.png` : 'test-results/edges.png' })
  })
})
