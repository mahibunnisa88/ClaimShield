import { useState } from 'react'
import { useStore, rupees, shortRupees, day, time, policyStatus, nameOf, moveClaim, openDoc, canMove, approvalBlock, verifyDoc, requestDocs, decideApplication, markAnswered, OFFICER_LIMIT } from '../store.js'
import { CATEGORIES, cat, planById } from '../data.js'
import { Badge, Table, Facts, Field, Empty, Avatar, attempt } from '../components.jsx'
import { Stats, Timeline, DocList, Tabs } from './Customer.jsx'
import { Donut, Columns, Line } from '../charts.jsx'

const planOf = (s, c) => planById(s.policies.find((p) => p.id === c.policyId).planId)
const COLS = ['Claim', 'Customer', 'Plan', 'Amount', 'Status', '']
const rows = (s, list, word = 'Open') => list.map((c) => ({ key: c.id, cells: [c.number, nameOf(c.by), planOf(s, c).name, rupees(c.amount), <Badge s={c.status} />, <a className="btn line slim" href={'#claim-' + c.id}>{word}</a>] }))
const Hello = ({ me, text }) => <div className="hello"><Avatar name={me.name} big /><div><h1>Hello, {me.name}</h1><p>{text}</p></div></div>
const needsManager = (c) => c.status === 'ESCALATED' || (c.status === 'UNDER_REVIEW' && c.amount > OFFICER_LIMIT)

export function Dashboard({ me }) {
  const s = useStore()
  if (me.role === 'CLAIMS_OFFICER') {
    const fresh = s.claims.filter((c) => c.status === 'SUBMITTED'), second = s.claims.filter((c) => c.status === 'UNDER_REVIEW' && !approvalBlock(c, me)), pay = s.claims.filter((c) => c.status === 'APPROVED')
    return <><Hello me={me} text={`${fresh.length + second.length + pay.length} claims need an officer today.`} />
      <Stats items={[['New claims', fresh.length, 'claims'], ['Ready for your decision', second.length, 'claims'], ['Approved, to settle', pay.length, 'claims'], ['New applications', s.applications.filter((a) => a.status === 'PENDING').length, 'applications']]} />
      <h2>Ready for your decision</h2><div className="sheet"><Table cols={COLS} rows={rows(s, second, 'Decide')} empty="No claim is waiting for your approval." /></div>
      <h2>New claims to review</h2><div className="sheet"><Table cols={COLS} rows={rows(s, fresh, 'Review')} empty="All new claims have been picked up." /></div>
      <h2>Approved, waiting for settlement</h2><div className="sheet"><Table cols={COLS} rows={rows(s, pay, 'Settle')} empty="Nothing to settle." /></div></>
  }
  return <><Hello me={me} text={me.role === 'AUDITOR' ? 'Reports and the full record of actions.' : 'Decisions, people and numbers in one place.'} />
    <Stats items={[['Customers', s.users.length, me.role === 'AUDITOR' ? 'reports' : 'customers'], ['Active policies', s.policies.filter((p) => policyStatus(p) === 'ACTIVE').length, 'policies'], ['Total claims', s.claims.length, 'claims'], ['Pending approvals', s.claims.filter(needsManager).length, me.role === 'AUDITOR' ? 'claims' : 'approvals']]} />
    {me.role === 'CLAIMS_MANAGER' && <><h2>Waiting for a manager</h2><div className="sheet"><Table cols={COLS} rows={rows(s, s.claims.filter(needsManager), 'Decide')} empty="No claim is waiting for you." /></div></>}
    <h2>How claims are moving</h2><Charts s={s} />
    {me.role === 'AUDITOR' && <><h2>Latest actions</h2><div className="sheet"><AuditTable list={s.audit.slice(0, 8)} /></div></>}</>
}
const monthsBack = () => [...Array(6)].map((_, i) => { const d = new Date(); d.setDate(1); d.setMonth(d.getMonth() - 5 + i); return d })
const same = (v, d) => { const x = new Date(v.length === 10 ? v + 'T00:00' : v); return x.getMonth() === d.getMonth() && x.getFullYear() === d.getFullYear() }
function Charts({ s }) {
  const months = monthsBack(), label = (d) => d.toLocaleDateString('en-IN', { month: 'short' })
  return <div className="charts">
    <section className="sheet"><h3>Claims by status</h3><Donut label="Claims by status" rows={['SUBMITTED', 'UNDER_REVIEW', 'ESCALATED', 'APPROVED', 'SETTLED', 'REJECTED'].map((id) => ({ id, n: s.claims.filter((c) => c.status === id).length }))} /></section>
    <section className="sheet"><h3>Amount claimed each month</h3><Line label="Amount claimed each month" fmt={shortRupees} rows={months.map((d) => ({ label: label(d), n: s.claims.filter((c) => same(c.created, d)).reduce((t, c) => t + c.amount, 0) }))} /></section>
    <section className="sheet"><h3>Policies started each month</h3><Columns label="Policies started each month" rows={months.map((d) => ({ label: label(d), n: s.policies.filter((p) => same(p.start, d)).length }))} /></section>
    <section className="sheet"><h3>Policies by type</h3><Columns label="Policies by type" rows={CATEGORIES.map((c) => ({ label: c.name, n: s.policies.filter((p) => planById(p.planId).category === c.id).length }))} /></section>
  </div>
}

export function Claims() {
  const s = useStore(), [st, setSt] = useState(''), [q, setQ] = useState('')
  const list = s.claims.filter((c) => (!st || c.status === st) && `${c.number} ${nameOf(c.by)}`.toLowerCase().includes(q.trim().toLowerCase()))
  return <><h1>Claims</h1><Field label="Search by claim number or customer"><input id="s-claims" type="search" value={q} onChange={(e) => setQ(e.target.value)} /></Field><Tabs value={st} set={setSt} items={s.claims} /><div className="sheet"><Table cols={COLS} rows={rows(s, list)} empty="No claim matches." /></div></>
}
export function Approvals() {
  const s = useStore()
  return <><h1>Pending approvals</h1><p>Claims above {rupees(OFFICER_LIMIT)}, and claims that an officer sent to you.</p><div className="sheet"><Table cols={COLS} rows={rows(s, s.claims.filter(needsManager), 'Decide')} empty="No claim is waiting for you." /></div></>
}

export function ClaimReview({ arg, me }) {
  const s = useStore(), c = s.claims.find((x) => x.id === +arg), [why, setWhy] = useState('')
  if (!c) return <Empty title="Claim not found" text="Check the number and try again." to="claims" action="All claims" />
  const p = s.policies.find((x) => x.id === c.policyId), plan = planById(p.planId), u = s.users.find((x) => x.username === c.by), old = s.claims.filter((x) => x.by === c.by && x.id !== c.id)
  const staff = me.role !== 'AUDITOR', block = canMove(c, 'APPROVED') ? approvalBlock(c, me) : ''
  const act = async (to, ok) => { if (await attempt(() => moveClaim(c.id, to, why), ok)) setWhy('') }
  return <><a className="back" href="#claims">All claims</a>
    <div className="claimtop" style={{ '--c': cat(plan.category).color }}><div><h1>{c.number}</h1><p>{nameOf(c.by)}, {plan.name}</p></div><div><strong>{rupees(c.amount)}</strong><Badge s={c.status} /></div></div>
    {c.duplicate && <p className="warn box">Possible duplicate: another claim has the same policy and incident date.</p>}
    <div className="review">
      <section className="sheet"><h2>Customer and policy</h2><Facts rows={[['Customer', u.name], ['Phone', u.phone], u.nid && ['National ID', u.nid], ['Policy', p.number], ['Valid', `${day(p.start)} to ${day(p.end)}`], ['Cover', rupees(p.cover)], ['Cover left', rupees(p.remaining)]]} /><h3>Earlier claims</h3>{old.length ? <ul className="old">{old.map((x) => <li key={x.id}><a href={'#claim-' + x.id}>{x.number}</a> {rupees(x.amount)} <Badge s={x.status} /></li>)}</ul> : <p className="none">None.</p>}</section>
      <section className="sheet"><h2>What happened</h2><Facts rows={[['Incident date', day(c.incident)], ['Filed', day(c.created)], ['Type', cat(plan.category).name]]} /><p>{c.description}</p><h2>Documents</h2><DocList docs={c.docs} onVerify={staff ? (d) => attempt(() => verifyDoc(d.id), 'Document verified.') : null} /></section>
      <section className="sheet"><h2>Progress</h2><Timeline c={c} /></section>
    </div>
    {staff && !['SETTLED', 'REJECTED'].includes(c.status) && <section className="decide"><h2>{c.status === 'SUBMITTED' ? 'Start the review' : c.status === 'APPROVED' ? 'Settle the claim' : 'Make a decision'}</h2>
      {block && <p className="warn box">{block}</p>}
      <Field label="Reason or note" hint="Saved in the audit log and shown to the customer"><textarea id="d-why" rows={3} maxLength={500} value={why} onChange={(e) => setWhy(e.target.value)} /></Field>
      <div className="row">
        {canMove(c, 'UNDER_REVIEW') && <button className="btn" onClick={() => act('UNDER_REVIEW', 'Review started. You are now the reviewer.')}>Start review</button>}
        {canMove(c, 'APPROVED') && <button className="btn go" disabled={!!block} onClick={() => act('APPROVED', 'Claim approved.')}>Approve</button>}
        {canMove(c, 'ESCALATED') && me.role === 'CLAIMS_OFFICER' && <button className="btn" onClick={() => act('ESCALATED', 'Sent to the claims manager.')}>Send to manager</button>}
        {canMove(c, 'SETTLED') && <button className="btn go" onClick={() => act('SETTLED', 'Claim settled. The cover has been reduced.')}>Settle {rupees(c.amount)}</button>}
        {canMove(c, 'REJECTED') && <button className="btn stopit" onClick={() => act('REJECTED', 'Claim rejected.')}>Reject</button>}
        {c.status !== 'APPROVED' && <button className="btn line" onClick={async () => { if (await attempt(() => requestDocs(c.id, why), 'The customer has been asked for the document.')) setWhy('') }}>Request a document</button>}
      </div></section>}
    {me.role !== 'CLAIMS_OFFICER' && <><h2>Activity on this claim</h2><div className="sheet"><AuditTable list={s.audit.filter((a) => a.target === c.number)} /></div></>}</>
}

export function Applications() {
  const s = useStore(), [open, setOpen] = useState(''), [why, setWhy] = useState('')
  const wait = s.applications.filter((a) => a.status === 'PENDING'), done = s.applications.filter((a) => a.status !== 'PENDING')
  const decide = async (id, ok) => { if (await attempt(() => decideApplication(id, ok, why), ok ? 'Policy issued.' : 'Application rejected.')) { setOpen(''); setWhy('') } }
  return <><h1>Policy applications</h1>{wait.length ? <div className="apps">{wait.map((a) => { const p = planById(a.planId); return <article key={a.id} className="sheet"><header><h2>{nameOf(a.by)}</h2><Badge s={a.status} /></header><Facts rows={[['Application', a.number], ['Plan', p.name], ['Cover', rupees(a.cover)], ['Premium', rupees(a.premium)], ['Nominee', a.nominee], ['Sent', day(a.created)]]} />{open === a.id ? <><Field label="Reason"><textarea id="app-why" rows={2} value={why} onChange={(e) => setWhy(e.target.value)} /></Field><div className="row"><button className="btn go" onClick={() => decide(a.id, true)}>Issue policy</button><button className="btn stopit" onClick={() => decide(a.id, false)}>Reject</button><button className="btn line" onClick={() => setOpen('')}>Cancel</button></div></> : <button className="btn" onClick={() => { setOpen(a.id); setWhy('') }}>Review application</button>}</article> })}</div> : <p className="none">No application is waiting.</p>}
    {done.length > 0 && <><h2>Decided</h2><div className="sheet"><Table cols={['Application', 'Customer', 'Plan', 'Decided by', 'Reason', 'Status']} rows={done.map((a) => [a.number, nameOf(a.by), planById(a.planId).name, nameOf(a.decidedBy), a.reason, <Badge s={a.status} />])} /></div></>}</>
}
export function Documents() {
  const s = useStore()
  const list = s.claims.flatMap((c) => c.docs.map((d) => ({ c, d }))).filter((x) => !x.d.verified && !['SETTLED', 'REJECTED'].includes(x.c.status))
  return <><h1>Documents to check</h1><div className="sheet"><Table cols={['File', 'Claim', 'Customer', 'Added', '']} rows={list.map(({ c, d }) => ({ key: d.id, cells: [<button className="aslink" onClick={() => attempt(() => openDoc(d))}>{d.name}</button>, <a href={'#claim-' + c.id}>{c.number}</a>, nameOf(c.by), day(d.at), <button className="btn line slim" onClick={() => attempt(() => verifyDoc(d.id), 'Document verified.')}>Verify</button>] }))} empty="All documents are checked." /></div></>
}
export function Customers() {
  const s = useStore(), [q, setQ] = useState('')
  const list = s.users.filter((u) => u.role === 'POLICY_HOLDER' && `${u.name} ${u.email}`.toLowerCase().includes(q.trim().toLowerCase()))
  return <><h1>Customers</h1><Field label="Search by name or email"><input id="s-cust" type="search" value={q} onChange={(e) => setQ(e.target.value)} /></Field><div className="sheet"><Table cols={['Name', 'Email', 'Phone', 'National ID', 'Policies', 'Claims']} rows={list.map((u) => [u.name, u.email, u.phone, u.nid ? u.nid : 'Not given', s.policies.filter((p) => p.holder === u.username).length, s.claims.filter((c) => c.by === u.username).length])} empty="No customer matches." /></div></>
}
export function Policies() {
  const s = useStore()
  return <><h1>All policies</h1><div className="sheet"><Table cols={['Policy', 'Customer', 'Plan', 'Cover left', 'Ends', 'Status']} rows={s.policies.map((p) => [<a href={'#policy-' + p.id}>{p.number}</a>, nameOf(p.holder), planById(p.planId).name, `${shortRupees(p.remaining)} of ${shortRupees(p.cover)}`, day(p.end), <Badge s={policyStatus(p)} />])} /></div></>
}
export function PolicyView({ arg }) {
  const s = useStore(), p = s.policies.find((x) => x.id === +arg)
  if (!p) return <Empty title="Policy not found" text="Check the number and try again." to="policies" action="All policies" />
  return <><a className="back" href="#policies">All policies</a><div className="head"><h1>{p.number}</h1><Badge s={policyStatus(p)} /></div><div className="sheet"><Facts rows={[['Customer', nameOf(p.holder)], ['Plan', planById(p.planId).name], ['Cover', rupees(p.cover)], ['Cover left', rupees(p.remaining)], ['Premium', rupees(p.premium)], ['Valid', `${day(p.start)} to ${day(p.end)}`]]} /></div><h2>Claims on this policy</h2><div className="sheet"><Table cols={COLS} rows={rows(s, s.claims.filter((c) => c.policyId === p.id))} empty="No claims on this policy." /></div></>
}
export function Officers() {
  const { officers } = useStore()
  return <><h1>Officers</h1><div className="sheet"><Table cols={['Officer', 'Reviewed', 'Open now', 'Decisions given', 'Average time to next step']} rows={officers.map((o) => [o.fullName, o.reviewed, o.openNow, o.decisions, o.averageDays === null ? 'No data' : `${o.averageDays} days`])} empty="No officers yet." /></div></>
}
export function Reports() {
  const s = useStore(), r = s.report
  return <><h1>Claims summary</h1><p>{r.totalClaims} claims, {rupees(r.totalClaimedAmount)} claimed in total.</p><div className="sheet"><Table cols={['Status', 'Policy type', 'Claims', 'Amount claimed']} rows={r.rows.map((x) => [<Badge s={x.status} />, cat(x.policyType.toLowerCase()).name, x.claimCount, rupees(x.totalClaimedAmount)])} empty="No claims yet." /></div><h2>Charts</h2><Charts s={s} /></>
}
export function Messages() {
  const { messages } = useStore()
  return <><h1>Messages</h1><p>Sent from the Contact us page.</p>{messages.length ? <div className="apps">{messages.map((m) => <article key={m.id} className="sheet"><header><h2>{m.fullName}</h2><span className={m.answeredBy ? 'badge APPROVED' : 'badge PENDING'}>{m.answeredBy ? 'Answered' : 'New'}</span></header><Facts rows={[['Topic', m.topic], ['Email', m.email], ['Sent', time(m.createdAt)], m.answeredBy && ['Answered by', nameOf(m.answeredBy)]]} /><p className="msg">{m.message}</p>{!m.answeredBy && <button className="btn" onClick={() => attempt(() => markAnswered(m.id), 'Marked as answered.')}>Mark as answered</button>}</article>)}</div> : <Empty title="No messages" text="Messages from visitors and customers appear here." to="dashboard" action="Go to dashboard" />}</>
}
const words = (a) => { const t = a.toLowerCase().replace(/_/g, ' ').replace('sod violation denied', 'approval refused: same reviewer').replace('approval limit denied', 'approval refused: above limit'); return t[0].toUpperCase() + t.slice(1) }
const AuditTable = ({ list }) => <Table cols={['When', 'Who', 'Action', 'Record', 'Details']} rows={list.map((a) => ({ key: a.id, cells: [time(a.at), nameOf(a.by), words(a.action), a.target, a.details || 'None'] }))} empty="No recorded actions." />
export function Audit() {
  const s = useStore(), [who, setWho] = useState('')
  const list = [...s.audit].sort((a, b) => (a.at < b.at ? 1 : -1)).filter((a) => !who || a.by === who)
  return <><h1>Audit log</h1><Field label="Person"><select id="s-who" value={who} onChange={(e) => setWho(e.target.value)}><option value="">Everyone</option>{[...new Set(s.audit.map((a) => a.by))].map((u) => <option key={u} value={u}>{nameOf(u)}</option>)}</select></Field><div className="sheet"><AuditTable list={list} /></div></>
}
