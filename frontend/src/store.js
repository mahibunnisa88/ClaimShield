/* Talks to the Spring Boot API and keeps the latest answer for the screens.
   The server checks every rule again; the checks here only give faster messages. */
import { useSyncExternalStore } from 'react'
import { PLANS, planById, setPlans } from './data.js'

const API = (import.meta.env.VITE_API_URL || '') + '/api/v1'
const TOKEN = 'revanthassure-token', COMPARE = 'revanthassure-compare'
export const OFFICER_LIMIT = 50000 // app.claims.officer-approval-limit
const MAX_FILE = 2097152 // app.documents.max-size-bytes

export const ROLE = { POLICY_HOLDER: 'Policy holder', CLAIMS_OFFICER: 'Claims officer', CLAIMS_MANAGER: 'Claims manager', AUDITOR: 'Auditor' }
export const STATUS = { SUBMITTED: 'Submitted', UNDER_REVIEW: 'Under review', ESCALATED: 'With manager', APPROVED: 'Approved', SETTLED: 'Settled', REJECTED: 'Rejected', ACTIVE: 'Active', EXPIRED: 'Expired', CANCELLED: 'Cancelled', PENDING: 'Pending' }
/* Same transition table as ClaimStatus.java */
const MOVES = { SUBMITTED: ['UNDER_REVIEW', 'REJECTED'], UNDER_REVIEW: ['APPROVED', 'REJECTED', 'ESCALATED'], ESCALATED: ['APPROVED', 'REJECTED'], APPROVED: ['SETTLED'], REJECTED: [], SETTLED: [] }
export const canMove = (claim, to) => MOVES[claim.status].includes(to)

/* ---------- browser storage (sign-in token and compare list only) ---------- */
const load = (k) => { try { return localStorage.getItem(k) } catch { return null } }
const save = (k, v) => { try { v === null ? localStorage.removeItem(k) : localStorage.setItem(k, v) } catch { /* works until the tab closes */ } }
let token = load(TOKEN)

const EMPTY = { me: null, users: [], policies: [], claims: [], applications: [], notes: [], audit: [], payments: [], officers: [], messages: [], report: null }
let state = { ...EMPTY, ready: false, offline: false, compare: [] }
try { state.compare = JSON.parse(load(COMPARE)) || [] } catch { /* start empty */ }
let names = {}
const subs = new Set()
function set(patch) { state = { ...state, ...patch }; subs.forEach((f) => f()) }
export const useStore = () => useSyncExternalStore((f) => (subs.add(f), () => subs.delete(f)), () => state)
export const useMe = () => useStore().me
export const nameOf = (u) => names[u] || u

/* ---------- API ---------- */
class ApiError extends Error { constructor(message, status) { super(message); this.status = status } }
async function call(method, path, body) {
  const headers = {}
  if (token) headers.Authorization = `Bearer ${token}`
  const form = body instanceof FormData
  if (body && !form) headers['Content-Type'] = 'application/json'
  let res
  try { res = await fetch(API + path, { method, headers, body: form ? body : body && JSON.stringify(body) }) } catch { throw new ApiError('The server cannot be reached. Check that the backend is running.', 0) }
  if (res.ok) return res
  const err = await res.json().catch(() => ({}))
  if (res.status >= 502) throw new ApiError('The server cannot be reached. Check that the backend is running.', 0)
  if (res.status === 401 && token && path !== '/auth/login') { signedOut(); throw new ApiError('Your session has ended. Sign in again.', 401) }
  const details = (err.details || []).map((d) => d.replace(/^[A-Z_]+: /, '').replace(/^\w+: (?=[A-Z])/, '')).join(' ')
  throw new ApiError(details || err.message || 'Something went wrong. Try again.', res.status)
}
const get = async (path) => (await call('GET', path)).json()
const fail = (msg) => { throw new Error(msg) }
const needReason = (r) => r.trim() || fail('Write a reason. It is saved in the audit log.')

/* ---------- server data -> screen data ---------- */
const hid = (id) => 'h' + id
const learn = (id, name) => { if (id && name) names[id] = name }
const toPlan = (p) => ({ id: p.code, category: p.category.toLowerCase(), name: p.name, desc: p.description, cover: p.coverageAmount, premium: p.premium, years: p.termYears, age: [p.minAge, p.maxAge], popular: p.popularity, benefits: p.benefits, exclusions: p.exclusions, docs: p.documents, conditions: p.claimConditions })
const toPolicy = (p) => (learn(hid(p.holderId), p.holderName), { id: p.id, number: p.policyNumber, holder: hid(p.holderId), planId: p.planCode, cover: p.coverageAmount, remaining: p.remainingCoverage, premium: p.premium, start: p.startDate, end: p.endDate, status: p.status })
const toClaim = ({ claim: c, steps, documents }) => {
  const by = hid(c.holderId)
  learn(by, c.holderName)
  steps.forEach((x) => learn(x.username, x.fullName))
  return {
    id: c.id, number: c.claimNumber, policyId: c.policyId, by, amount: c.claimedAmount, status: c.status, incident: c.incidentDate, description: c.description || '', created: c.createdAt, duplicate: c.duplicateFlag, reviewedBy: c.reviewedBy, approvedBy: c.approvedBy,
    docs: documents.map((d) => ({ id: d.id, name: d.fileName, size: d.sizeBytes, type: d.contentType, verified: d.verified, at: d.uploadedAt })),
    steps: [{ by, action: 'SUBMITTED', at: c.createdAt, note: '' }, ...steps.map((x) => ({ by: x.username, action: x.action, at: x.createdAt, note: x.note || '' }))],
  }
}
const toApplication = (a) => (learn(hid(a.holderId), a.holderName), learn(a.decidedBy, a.decidedByName), { id: a.id, number: a.applicationNumber, by: hid(a.holderId), planId: a.planCode, cover: a.coverageAmount, premium: a.premium, nominee: `${a.nomineeName} (${a.nomineeRelation.toLowerCase()})`, status: a.status, reason: a.reason, decidedBy: a.decidedBy, created: a.createdAt })
const toMe = (m) => ({ username: m.holderId ? hid(m.holderId) : m.username, login: m.username, name: m.fullName, role: m.role, email: m.email, phone: m.phone || '', nid: m.nationalId || '', address: m.address || '', dob: m.dateOfBirth || '' })

let last = 0, running = null
/* Loads everything the signed-in role may see */
export function refresh() {
  if (!token) return Promise.resolve()
  running ??= (async () => {
    const me = toMe(await get('/me'))
    const holder = me.role === 'POLICY_HOLDER', auditor = me.role === 'AUDITOR', manager = me.role === 'CLAIMS_MANAGER', staff = !holder && !auditor
    const when = (ok, path) => (ok ? get(path) : [])
    const [policies, claims, notes, applications, payments, customers, officers, audit, messages, report] = await Promise.all([
      get('/policies'), get('/claims'), get('/me/notifications'), when(!auditor, '/applications'), when(holder, '/payments'),
      when(!holder, '/policy-holders'), when(manager, '/officers'), when(manager || auditor, '/audit'), when(staff, '/contact'), manager || auditor ? get('/reports/claims-summary') : null])
    if (!token) return
    learn(me.username, me.name); learn(me.login, me.name)
    audit.forEach((a) => learn(a.username, a.fullName))
    last = Date.now()
    set({
      me, report, officers, messages,
      policies: policies.map(toPolicy), claims: claims.map(toClaim), applications: applications.map(toApplication),
      notes: notes.map((n) => ({ id: n.id, text: n.message, go: n.link, read: n.isRead, at: n.createdAt })),
      payments: payments.map((x) => ({ id: x.receiptNumber, policyId: x.policyId, amount: x.amount, at: x.paidAt })),
      users: customers.map((u) => (learn(hid(u.id), u.fullName), { username: hid(u.id), name: u.fullName, email: u.email, phone: u.phone, nid: u.nationalId, role: 'POLICY_HOLDER' })),
      audit: audit.map((a) => ({ id: a.id, by: a.username, action: a.action, target: a.reference, details: a.details, at: a.timestamp })),
    })
  })().finally(() => { running = null })
  return running
}
/* Picks up other people's changes when the person moves around the site */
export const refreshSoon = () => { if (token && state.me && Date.now() - last > 4000) refresh().catch(() => {}) }

export async function start() {
  set({ offline: false })
  try {
    setPlans((await get('/plans')).map(toPlan))
    if (token) await refresh().catch((e) => { if (e.status !== 401) throw e })
    set({ ready: true, compare: state.compare.filter(planById) })
  } catch { set({ offline: true }) }
}
async function change(method, path, body) { const res = await call(method, path, body); await refresh(); return res }

/* ---------- formatting ---------- */
const pad = (n) => String(n).padStart(2, '0')
export const today = () => { const d = new Date(); return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}` }
export const rupees = (n) => '₹' + Number(n).toLocaleString('en-IN', { maximumFractionDigits: 2 })
export const shortRupees = (n) => (n >= 1e7 ? `₹${+(n / 1e7).toFixed(2)} crore` : n >= 1e5 ? `₹${+(n / 1e5).toFixed(2)} lakh` : rupees(n))
export const day = (v) => new Date(v.length === 10 ? v + 'T00:00' : v).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' })
export const time = (v) => new Date(v).toLocaleString('en-IN', { day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' })
export const policyStatus = (p) => p.status
export const daysLeft = (p) => Math.round((new Date(p.end) - new Date(today())) / 864e5)

/* ---------- account ---------- */
export async function login(username, password) {
  const r = await (await call('POST', '/auth/login', { username: username.trim(), password })).json()
  token = r.token; save(TOKEN, token)
  try { await refresh() } catch (e) { signedOut(); throw e }
  return state.me
}
function signedOut() { token = null; names = {}; save(TOKEN, null); set({ ...EMPTY }) }
export const logout = signedOut
export const register = (f) => call('POST', '/auth/register', { fullName: f.name, email: f.email.trim(), phone: f.phone, dateOfBirth: f.dob, address: f.address, password: f.password })
export const forgotPassword = (email) => call('POST', '/auth/forgot-password', { email: email.trim() })
export const resetPassword = (email, code, newPassword) => call('POST', '/auth/reset-password', { email: email.trim(), code: code.trim(), newPassword })
export const changePassword = (currentPassword, newPassword) => call('POST', '/me/password', { currentPassword, newPassword })
export const updateProfile = (f) => change('PUT', '/me', { fullName: f.name, email: f.email, phone: f.phone, nationalId: f.nid, address: f.address })
export const readNotes = async () => { if (state.notes.some((n) => !n.read)) { await call('POST', '/me/notifications/read'); set({ notes: state.notes.map((n) => ({ ...n, read: true })) }) } }
export const sendMessage = (f) => call('POST', '/contact', { fullName: f.name, email: f.email, topic: f.topic, message: f.text })
export const markAnswered = (id) => change('POST', `/contact/${id}/answered`)

/* ---------- plans and policies ---------- */
export function toggleCompare(id) {
  const c = state.compare
  if (!c.includes(id) && c.length >= 3) fail('You can compare three plans at a time. Remove one first.')
  const next = c.includes(id) ? c.filter((x) => x !== id) : [...c, id]
  save(COMPARE, JSON.stringify(next)); set({ compare: next })
}
/* Same formula as the database function calculate_premium, for an instant answer while sliding */
export function quote(planId, cover, age) {
  const p = planById(planId)
  const factor = ['health', 'life'].includes(p.category) ? (age < 31 ? 0.9 : age < 46 ? 1 : age < 61 ? 1.35 : 1.7) : 1
  return Math.round(+((p.premium * (0.25 + 0.75 * (cover / p.cover)) * factor) / 10).toFixed(6)) * 10
}
export const applyForPolicy = async (f) => (await (await change('POST', '/applications', { planCode: f.planId, coverageAmount: +f.cover, age: +f.age, nomineeName: f.nominee, nomineeRelation: f.relation })).json()).applicationNumber
export const decideApplication = (id, ok, reason) => change('POST', `/applications/${id}/${ok ? 'approve' : 'reject'}`, { comment: needReason(reason) })
export const renew = (id) => change('POST', `/policies/${id}/renew`)

/* ---------- claims ---------- */
export function checkFile(file) {
  if (!/\.(pdf|jpe?g)$/i.test(file.name) || !['application/pdf', 'image/jpeg'].includes(file.type)) return `${file.name}: only PDF and JPG files are allowed.`
  if (file.size > MAX_FILE) return `${file.name}: the file is larger than 2 MB.`
  if (!file.size) return `${file.name}: the file is empty.`
  return ''
}
export function claimProblems(policy, incident, amount) {
  const out = []
  if (!policy) return out
  if (incident && incident > today()) out.push('The incident date cannot be in the future.')
  else if (incident && (incident < policy.start || incident > policy.end)) out.push(`This policy was not active on ${day(incident)}. It runs from ${day(policy.start)} to ${day(policy.end)}.`)
  if (amount > policy.remaining) out.push(`The amount is more than your remaining cover of ${rupees(policy.remaining)}.`)
  return out
}
export const isDuplicate = (policyId, incident) => state.claims.some((c) => c.policyId === policyId && c.incident === incident && c.status !== 'REJECTED')
async function upload(claimId, files) {
  const bad = []
  for (const f of files) { const form = new FormData(); form.append('file', f); try { await call('POST', `/claims/${claimId}/documents`, form) } catch (e) { bad.push(`${f.name}: ${e.message}`) } }
  return bad
}
export async function submitClaim(f, files) {
  const c = await (await call('POST', '/claims', { policyId: +f.policyId, incidentDate: f.incident, claimedAmount: +f.amount, description: f.description.trim() })).json()
  const bad = await upload(c.id, files)
  await refresh()
  return { id: c.id, number: c.claimNumber, bad }
}
export async function addDocs(claimId, files) { const bad = await upload(claimId, files); await refresh(); if (bad.length) fail(bad.join(' ')) }
export const verifyDoc = (docId) => change('POST', `/documents/${docId}/verify`)
export const requestDocs = (claimId, text) => change('POST', `/claims/${claimId}/request-document`, { comment: text.trim() || fail('Write which document you need.') })
/* The file needs the sign-in token, so it is fetched first and then shown in the new tab */
export async function openDoc(doc) {
  const tab = window.open('', '_blank')
  try {
    const url = URL.createObjectURL(await (await call('GET', `/documents/${doc.id}/file`)).blob())
    if (tab) tab.location.href = url
    else { const a = document.createElement('a'); a.href = url; a.download = doc.name; a.click() }
    setTimeout(() => URL.revokeObjectURL(url), 60000)
  } catch (e) { tab?.close(); throw e }
}
/* Why the signed-in person may not give the final approval, or '' when they may. */
export function approvalBlock(claim, user) {
  if (claim.reviewedBy === user.username) return 'You reviewed this claim, so another person must approve it.'
  if (user.role !== 'CLAIMS_MANAGER' && claim.amount > OFFICER_LIMIT) return `Claims above ${rupees(OFFICER_LIMIT)} need a claims manager.`
  return ''
}
const STEP = { UNDER_REVIEW: 'review', APPROVED: 'approve', REJECTED: 'reject', ESCALATED: 'escalate', SETTLED: 'settle' }
export const moveClaim = (id, to, reason = '') => change('POST', `/claims/${id}/${STEP[to]}`, { comment: to === 'UNDER_REVIEW' ? reason.trim() || null : needReason(reason) })
export { PLANS }
