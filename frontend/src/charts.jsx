import { useState } from 'react'
import { STATUS } from './store.js'

/* Colours checked for colour-blind separation. Every value is also written as text. */
export const COLORS = { SUBMITTED: '#2a78d6', UNDER_REVIEW: '#eda100', ESCALATED: '#7a5bd6', APPROVED: '#1baf7a', SETTLED: '#0f5e8c', REJECTED: '#e34948' }

export function Donut({ rows, label }) {
  const [hot, setHot] = useState(null)
  const all = rows.reduce((s, r) => s + r.n, 0) || 1
  let at = 0
  const R = 70, L = 2 * Math.PI * R, top = rows.find((r) => r.id === hot)
  return <div className="donut">
    <svg viewBox="0 0 200 200" role="img" aria-label={label}>{rows.filter((r) => r.n).map((r) => { const len = (r.n / all) * L, off = at; at += len; return <circle key={r.id} cx="100" cy="100" r={R} fill="none" stroke={COLORS[r.id]} strokeWidth={hot === r.id ? 34 : 28} strokeDasharray={`${Math.max(1, len - 2)} ${L}`} strokeDashoffset={-off} transform="rotate(-90 100 100)" onPointerEnter={() => setHot(r.id)} onPointerLeave={() => setHot(null)} /> })}<text x="100" y="102" textAnchor="middle" className="n">{top ? top.n : all}</text><text x="100" y="122" textAnchor="middle" className="t">{top ? STATUS[top.id] : 'claims'}</text></svg>
    <ul>{rows.map((r) => <li key={r.id} onPointerEnter={() => setHot(r.id)} onPointerLeave={() => setHot(null)}><i style={{ background: COLORS[r.id] }} />{STATUS[r.id]}<b>{r.n}</b></li>)}</ul>
  </div>
}

/* rows: [{ label, n }] */
export function Columns({ rows, fmt = String, label }) {
  const max = Math.max(1, ...rows.map((r) => r.n))
  return <div className="columns" role="img" aria-label={`${label}: ${rows.map((r) => `${r.label} ${fmt(r.n)}`).join(', ')}`}>{rows.map((r) => <div key={r.label} tabIndex={0} title={`${r.label}: ${fmt(r.n)}`}><b>{fmt(r.n)}</b><i style={{ height: `${(r.n / max) * 100}%` }} /><span>{r.label}</span></div>)}</div>
}

export function Line({ rows, fmt = String, label }) {
  const [hot, setHot] = useState(rows.length - 1)
  const W = 520, H = 190, max = Math.max(1, ...rows.map((r) => r.n)) * 1.15
  const x = (i) => 14 + (i * (W - 28)) / (rows.length - 1), y = (v) => H - 26 - (v / max) * (H - 60)
  const move = (e) => { const b = e.currentTarget.getBoundingClientRect(); setHot(Math.max(0, Math.min(rows.length - 1, Math.round((((e.clientX - b.left) / b.width) * W - 14) / ((W - 28) / (rows.length - 1)))))) }
  const pts = rows.map((r, i) => `${x(i)},${y(r.n)}`).join(' '), h = rows[hot]
  return <div className="line"><p><b>{fmt(h.n)}</b> in {h.label}</p><svg viewBox={`0 0 ${W} ${H}`} onPointerMove={move} role="img" aria-label={`${label}: ${rows.map((r) => `${r.label} ${fmt(r.n)}`).join(', ')}`}><path d={`M0 ${H - 26}H${W}`} stroke="#d5dee9" /><polygon points={`${x(0)},${H - 26} ${pts} ${x(rows.length - 1)},${H - 26}`} fill="#2a78d6" opacity=".12" /><polyline points={pts} fill="none" stroke="#2a78d6" strokeWidth="2.500" strokeLinejoin="round" /><path d={`M${x(hot)} 8V${H - 26}`} stroke="#0B2447" strokeDasharray="3 4" opacity=".5" /><circle cx={x(hot)} cy={y(h.n)} r="6" fill="#2a78d6" stroke="#fff" strokeWidth="2" />{rows.map((r, i) => <text key={r.label} x={x(i)} y={H - 6} textAnchor={i === 0 ? 'start' : i === rows.length - 1 ? 'end' : 'middle'}>{r.label}</text>)}</svg></div>
}
