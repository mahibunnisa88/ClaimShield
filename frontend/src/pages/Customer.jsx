import { useEffect, useState } from 'react'
import { useStore, useMe, rupees, shortRupees, day, time, policyStatus, daysLeft, today, submitClaim, claimProblems, isDuplicate, checkFile, addDocs, openDoc, changePassword, applyForPolicy, quote, renew, readNotes, updateProfile, nameOf, ROLE, STATUS, OFFICER_LIMIT } from '../store.js'
import { CATEGORIES, PLANS, cat, planById } from '../data.js'
import { Badge, Table, Facts, Field, Icon, Empty, Avatar, useDraft, toast, attempt } from '../components.jsx'
import { go } from '../router.js'
import { Password, RULE, RULE_TEXT } from './Auth.jsx'

/* The server sends a customer only their own records */
const mine = (s) => ({ policies: s.policies, claims: s.claims, apps: s.applications, payments: s.payments })
const OPEN = ['SUBMITTED', 'UNDER_REVIEW', 'ESCALATED', 'APPROVED']

/* Counts up to a number once, when the screen opens */
export function Count({ n }) {
  const [v, setV] = useState(n > 1 && !matchMedia('(prefers-reduced-motion: reduce)').matches ? 0 : n)
  useEffect(() => { if (v === n) return; const t = setTimeout(() => setV((x) => (x > n ? n : Math.min(n, x + Math.max(1, Math.ceil(n / 14))))), 45); return () => clearTimeout(t) }, [v, n])
  return v
}
export const Stats = ({ items }) => <div className="stats">{items.map(([t, n, to]) => <a key={t} href={'#' + to}><strong>{typeof n === 'number' ? <Count n={n} /> : n}</strong><span>{t}</span></a>)}</div>

export function PolicyCard({ p }) {
  const me = useMe()
  const plan = planById(p.planId), c = cat(plan.category), st = policyStatus(p), left = daysLeft(p), pct = Math.round((p.remaining / p.cover) * 100)
  return <article className="mypolicy" style={{ '--c': c.color }}>
    <img src={plan.img} alt="" style={{ objectPosition: plan.at }} />
    <div><header><h3>{plan.name}</h3><Badge s={st} /></header><p className="tiny">{p.number}, {day(p.start)} to {day(p.end)}</p>
      <div className="meter"><i style={{ width: pct + '%' }} /></div><p><b>{shortRupees(p.remaining)}</b> left of {shortRupees(p.cover)}</p>
      <div className="row"><a className="btn line" href={'#policy-' + p.id}>View details</a>{left <= 60 && me?.role === 'POLICY_HOLDER' && <button className="btn sun" onClick={() => attempt(() => renew(p.id), `${plan.name} is renewed for one year. Payment of ${rupees(p.premium)} recorded.`)}>Renew for {rupees(p.premium)}</button>}</div></div>
  </article>
}
const claimRows = (s, list) => list.map((c) => ({ key: c.id, cells: [<a href={'#claim-' + c.id}>{c.number}</a>, planById(s.policies.find((p) => p.id === c.policyId).planId).name, rupees(c.amount), day(c.created), <Badge s={c.status} />] }))
const CLAIM_COLS = ['Claim', 'Policy', 'Amount', 'Filed', 'Status']

export function Dashboard({ me }) {
  const s = useStore(), m = mine(s, me), active = m.policies.filter((p) => policyStatus(p) === 'ACTIVE')
  return <>
    <div className="hello"><Avatar name={me.name} big /><div><h1>Hello, {me.name}</h1><p>{today() && day(today())}</p></div></div>
    <Stats items={[['Total policies', m.policies.length, 'policies'], ['Active policies', active.length, 'policies'], ['Pending applications', m.apps.filter((a) => a.status === 'PENDING').length, 'applications'], ['Open claims', m.claims.filter((c) => OPEN.includes(c.status)).length, 'claims']]} />
    <div className="quick"><a href="#file-claim" style={{ '--c': '#FFA48F' }}><Icon name="claim" size={28} />File a claim</a><a href="#apply" style={{ '--c': '#FFCB45' }}><Icon name="plus" size={28} />Apply for insurance</a><a href="#policies" style={{ '--c': '#9CCFFF' }}><Icon name="policy" size={28} />Renew a policy</a><a href="#plans" style={{ '--c': '#5BD6BE' }}><Icon name="search" size={28} />Explore new plans</a></div>
    <h2>My active policies</h2>
    {active.length ? <div className="mypolicies">{active.map((p) => <PolicyCard key={p.id} p={p} />)}</div> : <Empty title="No active policy yet" text="Choose a plan and apply. An officer will check it and issue your policy." to="plans" action="See insurance plans" />}
    <h2>Recent claims</h2>
    <div className="sheet"><Table cols={CLAIM_COLS} rows={claimRows(s, m.claims.slice(0, 5))} empty="You have not filed a claim." /></div>
  </>
}
export function Policies({ me }) {
  const { policies } = mine(useStore(), me)
  return <><div className="head"><h1>My policies</h1><a className="btn" href="#apply">Apply for a policy</a></div>{policies.length ? <div className="mypolicies">{policies.map((p) => <PolicyCard key={p.id} p={p} />)}</div> : <Empty title="No policies yet" text="Once an application is approved, the policy appears here." to="apply" action="Apply for a policy" />}</>
}
export function PolicyView({ arg, me }) {
  const s = useStore(), p = s.policies.find((x) => x.id === +arg && x.holder === me.username)
  if (!p) return <Empty title="Policy not found" text="You can open only your own policies." to="policies" action="My policies" />
  const plan = planById(p.planId), claims = s.claims.filter((c) => c.policyId === p.id)
  return <><a className="back" href="#policies">My policies</a><div className="head"><h1>{plan.name}</h1><Badge s={policyStatus(p)} /></div>
    <PolicyCard p={p} />
    <div className="sheet"><Facts rows={[['Policy number', p.number], ['Cover', rupees(p.cover)], ['Remaining cover', rupees(p.remaining)], ['Premium', rupees(p.premium) + ' a year'], ['Starts', day(p.start)], ['Ends', day(p.end)]]} /></div>
    <h2>What is covered</h2><ul className="ticks">{plan.benefits.map((b) => <li key={b}><Icon name="check" size={20} />{b}</li>)}</ul>
    <h2>Claims on this policy</h2><div className="sheet"><Table cols={CLAIM_COLS} rows={claimRows(s, claims)} empty="No claims on this policy." /></div>
    {policyStatus(p) === 'ACTIVE' && <a className="btn" href="#file-claim">File a claim</a>}</>
}

/* ---------- apply ---------- */
export function Apply({ arg, me }) {
  const start = planById(arg)
  const age0 = me.dob ? Math.floor((Date.now() - new Date(me.dob)) / 31557600000) : ''
  const [f, set, clear] = useDraft('apply', { step: 1, planId: '', cover: 0, age: age0, nominee: '', relation: 'Spouse', ok: false })
  useEffect(() => { if (start) set({ planId: start.id, cover: start.cover, step: 2, ok: false }) }, [arg]) // eslint-disable-line
  const p = planById(f.planId), ageOk = p && +f.age >= p.age[0] && +f.age <= p.age[1]
  const send = async (e) => { e.preventDefault(); const id = await attempt(() => applyForPolicy(f)); if (id) { clear(); toast(`Application ${id} sent. An officer will check it.`); go('applications') } }
  return <><h1>Apply for a policy</h1>
    <ol className="wizard">{['Choose a plan', 'Your details', 'Check and send'].map((t, i) => <li key={t} className={f.step > i + 1 ? 'done' : f.step === i + 1 ? 'on' : ''} aria-current={f.step === i + 1 ? 'step' : undefined}>{t}</li>)}</ol>
    {f.step === 1 && <div className="pickplan">{PLANS.map((x) => <button key={x.id} aria-pressed={x.id === f.planId} style={{ '--c': cat(x.category).color }} onClick={() => set({ planId: x.id, cover: x.cover, step: 2 })}><img src={x.img} alt="" style={{ objectPosition: x.at }} /><b>{x.name}</b><span>{shortRupees(x.cover)}, {rupees(x.premium)} a year</span></button>)}</div>}
    {f.step === 2 && p && <form className="sheet form" onSubmit={(e) => { e.preventDefault(); if (ageOk) set({ step: 3 }) }}>
      <h2>{p.name}</h2>
      <Field label={`Cover: ${rupees(f.cover)}`}><input id="a-cover" type="range" min={p.cover / 2} max={p.cover * 2} step={p.cover / 10} value={f.cover} onChange={(e) => set({ cover: +e.target.value })} /></Field>
      <div className="cols"><Field label="Your age" error={f.age && !ageOk ? `This plan is for ages ${p.age[0]} to ${p.age[1]}.` : ''}><input id="a-age" type="number" required value={f.age} onChange={(e) => set({ age: e.target.value })} /></Field><Field label="Nominee name" hint="The person who receives the benefit"><input id="a-nom" required value={f.nominee} onChange={(e) => set({ nominee: e.target.value })} /></Field><Field label="Nominee is your"><select id="a-rel" value={f.relation} onChange={(e) => set({ relation: e.target.value })}>{['Spouse', 'Parent', 'Child', 'Sibling', 'Other'].map((x) => <option key={x}>{x}</option>)}</select></Field></div>
      <div className="row"><button type="button" className="btn line" onClick={() => set({ step: 1 })}>Change plan</button><button className="btn">Continue</button></div></form>}
    {f.step === 3 && p && <form className="sheet form" onSubmit={send}><h2>Check your application</h2><Facts rows={[['Plan', p.name], ['Applicant', me.name], ['Cover', rupees(f.cover)], ['Sample premium', rupees(quote(p.id, f.cover, +f.age)) + ' a year'], ['Nominee', `${f.nominee} (${f.relation.toLowerCase()})`], ['Documents to keep ready', p.docs.join(', ')]]} />
      <label className="check"><input id="a-ok" type="checkbox" required checked={f.ok} onChange={(e) => set({ ok: e.target.checked })} /><span>These details are correct</span></label>
      <div className="row"><button type="button" className="btn line" onClick={() => set({ step: 2 })}>Back</button><button className="btn">Send application</button></div></form>}
  </>
}
export function Applications({ me }) {
  const { apps } = mine(useStore(), me)
  return <><div className="head"><h1>My applications</h1><a className="btn" href="#apply">Apply for a policy</a></div><div className="sheet"><Table cols={['Application', 'Plan', 'Cover', 'Premium', 'Sent', 'Status']} rows={apps.map((a) => [a.number, planById(a.planId).name, shortRupees(a.cover), rupees(a.premium), day(a.created), <><Badge s={a.status} />{a.status === 'REJECTED' && <small className="why-no">{a.reason}</small>}</>])} empty="You have not applied for a policy yet." /></div></>
}

/* ---------- claims ---------- */
export function Upload({ docs, onAdd, onRemove }) {
  const [err, setErr] = useState('')
  const take = (files) => { const bad = [], good = []; for (const x of files) { const w = checkFile(x); w ? bad.push(w) : good.push(x) } setErr(bad.join(' ')); if (good.length) onAdd(good) }
  return <div className="upload"><label onDragOver={(e) => e.preventDefault()} onDrop={(e) => { e.preventDefault(); take(e.dataTransfer.files) }}><Icon name="doc" size={30} /><b>Choose files or drop them here</b><span>PDF or JPG, up to 2 MB each.</span><input type="file" multiple accept=".pdf,.jpg,.jpeg" onChange={(e) => { take(e.target.files); e.target.value = '' }} /></label>{err && <p className="err" role="alert">{err}</p>}{docs?.length > 0 && <ul>{docs.map((d, i) => <li key={i}><Icon name="check" size={18} />{d.name} ({Math.max(1, Math.round(d.size / 1024))} KB){onRemove && <button type="button" onClick={() => onRemove(i)}>Remove</button>}</li>)}</ul>}</div>
}
export function FileClaim({ me }) {
  const { policies } = mine(useStore(), me)
  const [f, set, clear] = useDraft('claim', { policyId: '', incident: '', amount: '', description: '' }), [files, setFiles] = useState([])
  const p = policies.find((x) => x.id === +f.policyId), problems = claimProblems(p, f.incident, +f.amount), dup = p && f.incident && isDuplicate(p.id, f.incident)
  if (!policies.length) return <Empty title="You need a policy first" text="A claim is filed on a policy that covers the incident." to="apply" action="Apply for a policy" />
  const send = async (e) => { e.preventDefault(); const c = await attempt(() => submitClaim(f, files)); if (c) { clear(); toast(c.bad.length ? `Claim ${c.number} is filed, but a file was not saved. ${c.bad.join(' ')}` : `Claim ${c.number} is filed.`, c.bad.length > 0); go('claim-' + c.id) } }
  return <><h1>File a claim</h1><form className="sheet form" onSubmit={send}>
    <Field label="Policy"><select id="k-pol" required value={f.policyId} onChange={(e) => set({ policyId: e.target.value })}><option value="">Choose a policy</option>{policies.map((x) => <option key={x.id} value={x.id}>{planById(x.planId).name} ({x.number})</option>)}</select></Field>
    {p && <p className="hintbar">Active from {day(p.start)} to {day(p.end)}. {rupees(p.remaining)} of cover left.</p>}
    <div className="cols"><Field label="Incident date"><input id="k-date" type="date" required max={today()} value={f.incident} onChange={(e) => set({ incident: e.target.value })} /></Field><Field label="Claim amount (₹)" hint={+f.amount > OFFICER_LIMIT ? `Above ${rupees(OFFICER_LIMIT)}, so a claims manager will decide.` : ''}><input id="k-amt" type="number" required min="1" step="0.01" inputMode="decimal" value={f.amount} onChange={(e) => set({ amount: e.target.value })} /></Field></div>
    <Field label="What happened?" hint={`${f.description.length} of 1000 characters`}><textarea id="k-text" required maxLength={1000} rows={4} value={f.description} onChange={(e) => set({ description: e.target.value })} /></Field>
    <Upload docs={files} onAdd={(d) => setFiles([...files, ...d])} onRemove={(i) => setFiles(files.filter((_, n) => n !== i))} />
    {problems.map((x) => <p key={x} className="err box" role="alert">{x}</p>)}
    {dup && <p className="warn box">You already have a claim for this policy and date. You can still file this one, but it will be marked as a possible duplicate.</p>}
    <button className="btn big" disabled={problems.length > 0}>File claim</button>
  </form></>
}
export function Claims({ me }) {
  const s = useStore(), { claims } = mine(s, me), [st, setSt] = useState('')
  return <><div className="head"><h1>My claims</h1><a className="btn" href="#file-claim">File a claim</a></div><Tabs value={st} set={setSt} items={claims} /><div className="sheet"><Table cols={CLAIM_COLS} rows={claimRows(s, claims.filter((c) => !st || c.status === st))} empty="No claims here." /></div></>
}
export const Tabs = ({ value, set, items }) => <div className="chips">{['', 'SUBMITTED', 'UNDER_REVIEW', 'ESCALATED', 'APPROVED', 'SETTLED', 'REJECTED'].filter((x) => !x || items.some((c) => c.status === x)).map((x) => <button key={x} aria-pressed={value === x} onClick={() => set(x)}>{x ? STATUS[x] : 'All'} {x ? items.filter((c) => c.status === x).length : items.length}</button>)}</div>

/* The road a claim travels. Finished steps show who acted, when and why. */
export function Timeline({ c }) {
  const has = (a) => c.steps.find((x) => x.action === a), big = c.amount > OFFICER_LIMIT || has('ESCALATED')
  const plan = c.status === 'REJECTED' ? c.steps.map((x) => x.action) : ['SUBMITTED', 'UNDER_REVIEW', ...(has('ESCALATED') ? ['ESCALATED'] : []), 'APPROVED', 'SETTLED']
  const words = { SUBMITTED: 'Claim filed', UNDER_REVIEW: 'Officer review', ESCALATED: 'Sent to manager', APPROVED: big ? 'Manager decision' : 'Final decision', SETTLED: 'Payment settled', REJECTED: 'Claim rejected' }
  const last = plan.reduce((n, a, i) => (has(a) ? i : n), 0)
  return <ol className="road">{plan.map((a, i) => { const x = has(a); return <li key={a} className={!x ? 'wait' : a === 'REJECTED' ? 'no' : i === last && !['SETTLED'].includes(a) ? 'now' : 'done'}><i><Icon name={a === 'REJECTED' ? 'close' : 'check'} size={18} /></i><b>{words[a]}</b><span>{x ? time(x.at) : 'Waiting'}</span>{x && a !== 'SUBMITTED' && <p>{x.note || 'No note'}<small>{nameOf(x.by)}</small></p>}</li> })}</ol>
}
export function ClaimView({ arg, me }) {
  const s = useStore(), c = s.claims.find((x) => x.id === +arg && x.by === me.username)
  if (!c) return <Empty title="Claim not found" text="You can open only your own claims." to="claims" action="My claims" />
  const p = s.policies.find((x) => x.id === c.policyId), plan = planById(p.planId)
  return <><a className="back" href="#claims">My claims</a>
    <div className="claimtop" style={{ '--c': cat(plan.category).color }}><div><h1>{c.number}</h1><p>{plan.name}, filed {day(c.created)}</p></div><div><strong>{rupees(c.amount)}</strong><Badge s={c.status} /></div></div>
    {c.duplicate && <p className="warn box">Marked as a possible duplicate: another claim has the same policy and incident date.</p>}
    <div className="split"><div className="sheet"><h2>Where your claim is</h2><Timeline c={c} /></div>
      <div className="sheet"><h2>Details</h2><Facts rows={[['Incident date', day(c.incident)], ['Policy', p.number], ['Cover left', rupees(p.remaining)]]} /><p>{c.description}</p><h2>Documents</h2><DocList docs={c.docs} />{['SUBMITTED', 'UNDER_REVIEW', 'ESCALATED'].includes(c.status) && <Upload onAdd={(d) => attempt(() => addDocs(c.id, d), 'Document added.')} />}</div></div></>
}
export const DocList = ({ docs, onVerify }) => docs.length ? <ul className="docs">{docs.map((d, i) => <li key={i}><Icon name="doc" size={22} /><span><button className="aslink" onClick={() => attempt(() => openDoc(d))}>{d.name}</button><small>{Math.max(1, Math.round(d.size / 1024))} KB, added {day(d.at)}</small></span>{d.verified ? <em>Verified</em> : onVerify ? <button className="btn line" onClick={() => onVerify(d)}>Verify</button> : <em className="todo">Not checked</em>}</li>)}</ul> : <p className="none">No documents attached.</p>

/* ---------- other ---------- */
export function Documents({ me }) {
  const { claims } = mine(useStore(), me)
  const rows = claims.flatMap((c) => c.docs.map((d) => [<button className="aslink" onClick={() => attempt(() => openDoc(d))}>{d.name}</button>, <a href={'#claim-' + c.id}>{c.number}</a>, `${Math.max(1, Math.round(d.size / 1024))} KB`, day(d.at), d.verified ? 'Verified' : 'Not checked']))
  return <><h1>Documents</h1><div className="sheet"><Table cols={['File', 'Claim', 'Size', 'Added', 'Check']} rows={rows} empty="Files you attach to a claim appear here." /></div></>
}
export function Payments({ me }) {
  const s = useStore(), { payments } = mine(s, me)
  return <><h1>Payments</h1><div className="sheet"><Table cols={['Receipt', 'Policy', 'Amount', 'Date']} rows={payments.map((x) => { const p = s.policies.find((y) => y.id === x.policyId); return [x.id, `${planById(p.planId).name} (${p.number})`, rupees(x.amount), day(x.at)] })} empty="No payments yet." /></div><p className="tiny">Premiums are recorded here. No online payment is taken.</p></>
}
export function Notifications({ me }) {
  const list = useStore().notes
  const [fresh] = useState(() => new Set(list.filter((n) => !n.read).map((n) => n.id)))
  useEffect(() => { readNotes().catch(() => {}) }, [])
  return <><h1>Notifications</h1>{list.length ? <ul className="notes">{list.map((n) => <li key={n.id} className={fresh.has(n.id) ? 'new' : ''}><a href={'#' + n.go}><Icon name="bell" size={22} /><span>{n.text}<small>{time(n.at)}</small></span></a></li>)}</ul> : <Empty title="Nothing new" text="Updates about claims and policies appear here." to="dashboard" action="Go to dashboard" />}</>
}
export function Profile({ me }) {
  const [f, setF] = useState({ name: me.name, email: me.email, phone: '', nid: '', address: me.address })
  const [old, setOld] = useState(''), [pw, setPw] = useState(''), [err, setErr] = useState(''), holder = me.role === 'POLICY_HOLDER'
  const newPassword = async (e) => { e.preventDefault(); if (!RULE.test(pw)) return setErr(RULE_TEXT); setErr(''); if (await attempt(() => changePassword(old, pw), 'Password changed.')) { setOld(''); setPw('') } }
  const on = (k) => ({ id: 'p-' + k, value: f[k], onChange: (e) => setF({ ...f, [k]: e.target.value }) })
  return <><div className="hello"><Avatar name={me.name} big /><div><h1>{me.name}</h1><p>{ROLE[me.role]}</p></div></div>
    <div className="split"><form className="sheet form" onSubmit={async (e) => { e.preventDefault(); if (await attempt(() => updateProfile(f), 'Profile saved.')) setF({ ...f, phone: '', nid: '' }) }}><h2>Personal details</h2><Field label="Full name"><input {...on('name')} required /></Field><Field label="Email"><input {...on('email')} type="email" required /></Field><Field label="New mobile number" hint={me.phone ? `Saved: ${me.phone}. Leave empty to keep it.` : ''}><input {...on('phone')} type="tel" pattern="[0-9]{10}" title="10 digits" /></Field>{holder && <><Field label="National ID" hint={me.nid ? `Saved: ${me.nid}. Leave empty to keep it.` : 'Helps us check your applications faster'}><input {...on('nid')} pattern="[A-Za-z0-9]{8,20}" title="8 to 20 letters or digits" autoComplete="off" /></Field><Field label="Address"><input {...on('address')} /></Field></>}<button className="btn">Save profile</button></form>
      <div className="sheet"><h2>Account</h2><Facts rows={[['Username', me.login], ['Role', ROLE[me.role]], me.dob && ['Date of birth', day(me.dob)]]} /><h2>Change password</h2><form onSubmit={newPassword}><Password id="p-old" label="Current password" value={old} onChange={setOld} auto="current-password" /><Password id="p-new" label="New password" value={pw} onChange={setPw} auto="new-password" error={err} /><button className="btn">Change password</button></form></div></div></>
}
