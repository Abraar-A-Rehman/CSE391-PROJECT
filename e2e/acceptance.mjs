import { mkdirSync } from 'node:fs'
import { chromium } from 'playwright-core'

// Usage: cd e2e && npm install && CHROME_PATH=/path/to/chrome BASE_URL=http://localhost:8080 node acceptance.mjs
// Runs the 8 acceptance scenarios in a real browser against a fresh database.
const BASE = process.env.BASE_URL ?? 'http://localhost:8080'
const SHOTS = process.env.SCREENSHOT_DIR ?? './screenshots/'
mkdirSync(SHOTS, { recursive: true })
const log = (...a) => console.log('✓', ...a)
const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH ?? '/usr/bin/google-chrome', args: ['--no-sandbox'] })
const errors = []
async function ctx(viewport = { width: 1280, height: 860 }) {
  const c = await browser.newContext({ viewport })
  const p = await c.newPage()
  p.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()) })
  p.on('pageerror', (e) => errors.push(String(e)))
  return p
}
const expectText = async (page, text) => { await page.getByText(text, { exact: false }).first().waitFor({ timeout: 8000 }) }

// TEST 1: register firm
const admin = await ctx()
await admin.goto(BASE + '/clients')
await admin.waitForURL(/\/login/)
await admin.getByRole('link', { name: 'Create a firm account' }).click()
await admin.fill('#firmName', 'Harbour Accounting')
await admin.fill('#fullName', 'Alice Admin')
await admin.fill('#email', 'alice@harbour.test')
await admin.fill('#password', 'short')
await admin.getByRole('button', { name: 'Create firm' }).click()
await expectText(admin, 'must be 10-72 characters')
log('validation error shown for weak password')
await admin.fill('#password', 'Password123')
await admin.getByRole('button', { name: 'Create firm' }).click()
await admin.waitForURL(/\/dashboard$/)
await admin.getByRole('link', { name: 'Clients', exact: true }).click()
await admin.waitForURL(/\/clients$/)
await expectText(admin, 'No clients yet.')
await expectText(admin, 'Harbour Accounting')
await admin.screenshot({ path: SHOTS + '01-empty-clients.png' })
log('TEST 1 firm registered, admin signed in')

// TEST 2: create client with all fields
await admin.getByRole('link', { name: 'Add client' }).click()
await admin.fill('#name', 'John Smith')
await admin.fill('#company', 'Smith & Co Pty Ltd')
await admin.fill('#email', 'john@smithco.test')
await admin.fill('#phone', '+61 2 9000 1234')
await admin.fill('#address', '1 George St, Sydney NSW 2000')
await admin.selectOption('#status', 'ACTIVE')
await admin.fill('#tags', 'vip'); await admin.keyboard.press('Enter')
await admin.fill('#tags', 'tax'); await admin.keyboard.press('Enter')
await admin.fill('#notes', 'Prefers phone calls in the morning.')
await admin.screenshot({ path: SHOTS + '02-client-form.png' })
await admin.getByRole('button', { name: 'Create client' }).click()
await admin.waitForURL(/\/clients\/\d+$/)
const clientUrl = admin.url()
await expectText(admin, 'Smith & Co Pty Ltd')
await expectText(admin, 'john@smithco.test')
log('TEST 2 client created:', clientUrl)

// TEST 3: add note
await admin.fill('#note', 'Called about BAS lodgement.')
await admin.getByRole('button', { name: 'Add note' }).click()
await expectText(admin, 'Called about BAS lodgement.')
const noteMeta = await admin.locator('.timeline-meta').first().innerText()
if (!noteMeta.includes('Alice Admin')) throw new Error('note author missing: ' + noteMeta)
await admin.screenshot({ path: SHOTS + '03-client-detail-notes.png', fullPage: true })
log('TEST 3 note added with author/time:', noteMeta.replace(/\n/g, ' | '))

// more clients for search
for (const [n, c] of [['Mary Wong', 'Opera House Ltd'], ['Peter Ng', 'Bondi Traders']]) {
  await admin.goto(BASE + '/clients/new')
  await admin.fill('#name', n); await admin.fill('#company', c)
  await admin.getByRole('button', { name: 'Create client' }).click()
  await admin.waitForURL(/\/clients\/\d+$/)
}
// TEST 4: search
await admin.goto(BASE + '/clients')
await admin.getByPlaceholder('Search by name or company').fill('wong')
await admin.waitForURL(/q=wong/)
await expectText(admin, '1 client')
await expectText(admin, 'Mary Wong')
await admin.getByPlaceholder('Search by name or company').fill('bondi')
await admin.waitForURL(/q=bondi/)
await expectText(admin, 'Peter Ng')
if (await admin.getByText('Mary Wong').count()) throw new Error('search did not filter')
log('TEST 4 search by name and company works')
await admin.getByPlaceholder('Search by name or company').fill('')
await admin.waitForURL(/\/clients$/)
await expectText(admin, '3 clients')
await admin.screenshot({ path: SHOTS + '04-client-list.png' })

// TEST 5: second device, same firm
const device2 = await ctx()
await device2.goto(BASE + '/login')
await device2.fill('#email', 'alice@harbour.test'); await device2.fill('#password', 'Password123')
await device2.getByRole('button', { name: 'Sign in' }).click()
await device2.waitForURL(/\/dashboard$/)
await expectText(device2, 'John Smith')
await device2.goto(clientUrl)
await device2.fill('#note', 'Note from device 2')
await device2.getByRole('button', { name: 'Add note' }).click()
await expectText(device2, 'Note from device 2')
await admin.goto(clientUrl)
await expectText(admin, 'Note from device 2')
log('TEST 5 change on device 2 visible on device 1')

// TEST 6: invite member
await admin.getByRole('link', { name: 'Team' }).click()
await admin.fill('#invite-email', 'mia@harbour.test')
await admin.getByRole('button', { name: 'Send invitation' }).click()
await expectText(admin, 'Share this link manually')
const link = await admin.locator('code.break').innerText()
await expectText(admin, 'mia@harbour.test')
await admin.screenshot({ path: SHOTS + '05-team.png', fullPage: true })
const member = await ctx()
await member.goto(link)
await expectText(member, 'Harbour Accounting')
await member.fill('#fullName', 'Mia Member'); await member.fill('#password', 'Password456')
await member.getByRole('button', { name: 'Accept invitation' }).click()
await member.waitForURL(/\/dashboard$/)
await expectText(member, 'John Smith')
if (await member.getByRole('link', { name: 'Team' }).count()) throw new Error('member sees Team link')
if (await member.getByRole('link', { name: 'Audit log' }).count()) throw new Error('member sees Audit link')
await member.goto(BASE + '/audit'); await member.waitForURL(/\/clients$/)
const apiStatus = await member.evaluate(async () => (await fetch('/api/audit-logs')).status)
if (apiStatus !== 403) throw new Error('member audit API status ' + apiStatus)
log('TEST 6 member joined, sees clients, blocked from admin pages and API (403)')

// TEST 7: second firm cannot see firm 1
const other = await ctx()
await other.goto(BASE + '/register')
await other.fill('#firmName', 'Other Firm'); await other.fill('#fullName', 'Oscar'); await other.fill('#email', 'oscar@other.test'); await other.fill('#password', 'Password789')
await other.getByRole('button', { name: 'Create firm' }).click()
await other.waitForURL(/\/dashboard$/)
await other.goto(BASE + '/clients')
await expectText(other, 'No clients yet.')
await other.goto(clientUrl)
await expectText(other, 'Client not found.')
const crossStatus = await other.evaluate(async (u) => (await fetch('/api/clients/' + u.split('/').pop())).status, clientUrl)
if (crossStatus !== 404) throw new Error('cross tenant status ' + crossStatus)
await other.screenshot({ path: SHOTS + '06-other-firm-denied.png' })
log('TEST 7 other firm gets 404 for firm 1 client')

// TEST 8: delete + audit
await member.goto(clientUrl)
await member.getByRole('button', { name: 'Delete', exact: true }).click()
await member.getByRole('dialog').getByRole('button', { name: 'Delete' }).click()
await member.waitForURL(/\/clients$/)
await admin.goto(BASE + '/audit')
await admin.locator('tbody .badge', { hasText: 'Deleted client' }).first().waitFor({ timeout: 8000 })
const row = await admin.locator('tbody tr').first().innerText()
if (!row.includes('Mia Member') || !row.includes('John Smith')) throw new Error('audit row: ' + row)
await admin.screenshot({ path: SHOTS + '07-audit-log.png' })
log('TEST 8 audit row:', row.replace(/\s+/g, ' '))

// Account sessions
await admin.goto(BASE + '/account')
await expectText(admin, 'This device')
const sessions = await admin.locator('.session-list li').count()
log('account page shows', sessions, 'signed-in devices')

// Session expiry handling: sign out other devices, device2 gets bounced to login
await admin.getByRole('button', { name: 'Sign out other devices' }).click()
await device2.goto(BASE + '/clients')
await device2.waitForURL(/\/login/)
log('revoked device redirected to login')

// Mobile layout
const mobile = await ctx({ width: 390, height: 844 })
await mobile.goto(BASE + '/login')
await mobile.fill('#email', 'alice@harbour.test'); await mobile.fill('#password', 'Password123')
await mobile.getByRole('button', { name: 'Sign in' }).click()
await mobile.waitForURL(/\/dashboard$/)
await mobile.goto(BASE + '/clients')
  await mobile.getByText('Mary Wong').first().waitFor()
await mobile.screenshot({ path: SHOTS + '08-mobile-list.png' })
await mobile.getByRole('button', { name: 'Menu' }).click()
await mobile.screenshot({ path: SHOTS + '09-mobile-menu.png' })
log('mobile layout rendered')

console.log('console errors:', errors.filter((e) => !/40[134]|Failed to load resource/.test(e)))
await browser.close()
