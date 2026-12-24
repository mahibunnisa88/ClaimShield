import { useEffect, useRef, useState } from 'react'
import { useStore, useMe, logout, ROLE, STATUS, shortRupees, rupees, toggleCompare } from './store.js'
import { CATEGORIES, cat } from './data.js'
import { go } from './router.js'
import coast from './images/coast.jpg'

/* ---------- icons ---------- */
const PATHS = {
  menu: 'M4 7h16M4 12h16M4 17h16', close: 'M6 6l12 12M18 6L6 18', bell: 'M6 16V11a6 6 0 0112 0v5l1.5 2h-15zM10 21h4', down: 'M6 9l6 6 6-6',
  health: 'M12 20s-7-4.5-7-10a4 4 0 017-2.6A4 4 0 0119 10c0 5.500-7 10-7 10zM9 11h6M12 8v6', life: 'M12 3a9 9 0 019 9H3a9 9 0 019-9zM12 12v7a2 2 0 01-4 0', motor: 'M4 16v-4l2-5h12l2 5v4zM4 12h16M7 16v2M17 16v2', home: 'M4 11l8-7 8 7v9H4zM10 20v-6h4v6', travel: 'M3 13l18-8-6 16-3-7zM12 14l4-4', business: 'M4 8h16v11H4zM9 8V5h6v3M4 13h16',
  grid: 'M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z', policy: 'M6 3h9l4 4v14H6zM9 12h7M9 16h7M14 3v5h5', claim: 'M5 4h14v17l-3-2-4 2-4-2-3 2zM9 9h6M9 13h6', plus: 'M12 5v14M5 12h14', doc: 'M6 3h9l4 4v14H6zM14 3v5h5', pay: 'M3 6h18v12H3zM3 10h18M7 15h3', user: 'M12 12a4 4 0 100-8 4 4 0 000 8zM4 21a8 8 0 0116 0', users: 'M9 11a4 4 0 100-8 4 4 0 000 8zM2 20a7 7 0 0114 0M17 4a4 4 0 010 7M22 20a7 7 0 00-4-6', chart: 'M4 20h16M7 20v-7M12 20V5M17 20v-10', log: 'M12 7v5l3 2M12 21a9 9 0 110-18 9 9 0 010 18z', out: 'M14 4h5v16h-5M4 12h11M11 8l4 4-4 4', check: 'M5 12l5 5 9-10', search: 'M11 18a7 7 0 100-14 7 7 0 000 14zM16 16l5 5', pause: 'M9 6v12M15 6v12', play: 'M8 5l11 7-11 7z', stamp: 'M9 12l2 2 4-5M12 3l8 3v6c0 5-4 8-8 9-4-1-8-4-8-9V6z',
}
export const Icon = ({ name, size = 22 }) => <svg className="ico" width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d={PATHS[name]} /></svg>
export const Logo = () => (
  <a className="logo" href="#home">
    <svg width="40" height="44" viewBox="0 0 40 44" aria-hidden="true"><path fill="var(--navy)" d="M20 0c6 4 13 5 20 5v18c0 11-9 18-20 21C9 41 0 34 0 23V5c7 0 14-1 20-5z" /><path fill="none" stroke="#9CCFFF" strokeWidth="3.500" strokeLinecap="round" strokeLinejoin="round" d="M12 22l6 6 11-13" /></svg>
    <span><b>RevanthAssure</b><small>Your Protection, Our Priority.</small></span>
  </a>
)

/* ---------- small pieces ---------- */
export const initials = (n) => n.split(' ').map((w) => w[0]).slice(0, 2).join('').toUpperCase()
export const Avatar = ({ name, big }) => <span className={big ? 'avatar big' : 'avatar'} aria-hidden="true">{initials(name)}</span>
export const Badge = ({ s }) => <span className={`badge ${s}`}>{STATUS[s] || s}</span>
export const Empty = ({ title, text, to, action }) => <div className="empty"><h2>{title}</h2><p>{text}</p>{to && <a className="btn" href={'#' + to}>{action}</a>}</div>
export const Field = ({ label, hint, error, children }) => <label className={error ? 'field bad' : 'field'}><span>{label}</span>{children}{hint && !error && <small>{hint}</small>}{error && <small className="err" role="alert">{error}</small>}</label>
export const Facts = ({ rows }) => <dl className="facts">{rows.filter(Boolean).map(([k, v]) => <div key={k}><dt>{k}</dt><dd>{v}</dd></div>)}</dl>

/* On a phone each row becomes a small card, with the column name beside each value */
export function Table({ cols, rows, empty = 'Nothing here yet.' }) {
  if (!rows.length) return <p className="none">{empty}</p>
  return <table><thead><tr>{cols.map((c) => <th key={c} scope="col">{c}</th>)}</tr></thead><tbody>{rows.map((r, i) => <tr key={r.key ?? i}>{(r.cells || r).map((c, j) => <td key={j} data-l={cols[j]}>{c}</td>)}</tr>)}</tbody></table>
}

let say = () => {}
export const toast = (text, bad) => say({ text, bad, id: Date.now() })
/* Runs one action at a time, so a double click cannot send it twice. Gives false when it failed. */
let busy = false
export async function attempt(fn, ok) {
  if (busy) return false
  busy = true
  document.documentElement.classList.add('busy')
  try { const r = await fn(); if (ok) toast(ok); return r ?? true } catch (e) { toast(e.message, true); return false } finally { busy = false; document.documentElement.classList.remove('busy') }
}
export function Toast() {
  const [t, setT] = useState(null)
  say = setT
  useEffect(() => { if (!t) return; const id = setTimeout(() => setT(null), t.bad ? 6500 : 3800); return () => clearTimeout(id) }, [t])
  return <div className="toasts" role="status">{t && <p key={t.id} className={t.bad ? 'toast bad' : 'toast'}>{t.text}<button onClick={() => setT(null)} aria-label="Close message"><Icon name="close" size={18} /></button></p>}</div>
}

/* Keeps an unfinished form if the page reloads. Never used for passwords. */
export function useDraft(key, initial) {
  const k = 'draft-' + key
  const [v, setV] = useState(() => { try { return { ...initial, ...JSON.parse(sessionStorage.getItem(k)) } } catch { return initial } })
  useEffect(() => { try { sessionStorage.setItem(k, JSON.stringify(v)) } catch { /* fine without it */ } }, [k, v])
  const clear = () => { try { sessionStorage.removeItem(k) } catch { /* fine */ } }
  return [v, (patch) => setV((o) => ({ ...o, ...patch })), clear]
}

/* Reveals a picture once, when it first scrolls into view */
export function Photo({ src, alt = '', at = '50% 50%', className = '' }) {
  const ref = useRef(null)
  useEffect(() => {
    const el = ref.current
    if (!('IntersectionObserver' in window)) return
    if (el.getBoundingClientRect().top < window.innerHeight) return
    el.classList.add('wait')
    const io = new IntersectionObserver(([e]) => { if (e.isIntersecting) { el.classList.remove('wait'); io.disconnect() } }, { threshold: 0.15 })
    io.observe(el)
    return () => io.disconnect()
  }, [])
  return <div ref={ref} className={'photo ' + className}><img src={src} alt={alt} style={{ objectPosition: at }} /></div>
}

export function PlanCard({ p }) {
  const { compare } = useStore(), c = cat(p.category), on = compare.includes(p.id)
  return (
    <article className="plan" style={{ '--c': c.color, '--s': c.soft }}>
      <a className="plan-pic" href={'#plan-' + p.id} tabIndex={-1} aria-hidden="true"><Photo src={p.img} at={p.at} /><span><Icon name={c.id} size={20} />{c.name}</span></a>
      <h3>{p.name}</h3>
      <p>{p.desc}</p>
      <dl><div><dt>Cover</dt><dd>{shortRupees(p.cover)}</dd></div><div><dt>Premium</dt><dd>{rupees(p.premium)}<small> a year</small></dd></div><div><dt>Term</dt><dd>{p.years} {p.years > 1 ? 'years' : 'year'}</dd></div></dl>
      <div className="row"><a className="btn" href={'#plan-' + p.id}>View details</a><button className="btn line" aria-pressed={on} onClick={() => attempt(() => toggleCompare(p.id))}>{on ? 'Added' : 'Compare'}</button></div>
    </article>
  )
}

/* ---------- header ---------- */
export function Header({ page }) {
  const me = useMe(), { notes } = useStore()
  const [open, setOpen] = useState(false), [menu, setMenu] = useState(false)
  const box = useRef(null)
  useEffect(() => {
    const shut = (e) => { if (e.key === 'Escape' || (e.type === 'pointerdown' && !box.current?.contains(e.target))) setMenu(false) }
    const move = () => { setOpen(false); setMenu(false) }
    addEventListener('pointerdown', shut); addEventListener('keydown', shut); addEventListener('hashchange', move)
    return () => { removeEventListener('pointerdown', shut); removeEventListener('keydown', shut); removeEventListener('hashchange', move) }
  }, [])
  const unread = me ? notes.filter((n) => !n.read).length : 0
  const links = [['home', 'Home'], ['plans', 'Insurance plans'], ...(me ? [['dashboard', 'Dashboard'], ['claims', 'Claims']] : []), ['about', 'About us'], ['contact', 'Contact us']]
  const active = { plan: 'plans', compare: 'plans', quote: 'plans', claim: 'claims', 'file-claim': 'claims' }[page] || page
  return (
    <header className="top">
      <div className="wrap">
        <Logo />
        <nav id="mainnav" className={open ? 'open' : ''} aria-label="Main">
          {links.map(([to, t]) => <a key={to} href={'#' + to} aria-current={active === to ? 'page' : undefined}>{t}</a>)}
          {!me && <a className="only-small" href="#login">Sign in</a>}
        </nav>
        <div className="me" ref={box}>
          {me ? <>
            <a className="bell" href="#notifications" aria-label={`Notifications, ${unread} unread`}><Icon name="bell" />{unread > 0 && <b>{unread}</b>}</a>
            <button className="who" aria-expanded={menu} onClick={() => setMenu(!menu)}><Avatar name={me.name} /><span><b>{me.name}</b><small>{ROLE[me.role]}</small></span><Icon name="down" size={18} /></button>
            {menu && <div className="drop"><p>Signed in as <b>{me.name}</b></p><a href="#dashboard">Dashboard</a><a href="#profile">My profile</a><button onClick={signOut}>Sign out</button></div>}
          </> : <><a className="btn line small-hide" href="#login">Sign in</a><a className="btn" href="#register">Get started</a></>}
          <button className="burger" aria-expanded={open} aria-controls="mainnav" aria-label="Menu" onClick={() => setOpen(!open)}><Icon name={open ? 'close' : 'menu'} /></button>
        </div>
      </div>
    </header>
  )
}
export const signOut = () => { logout(); go('home'); toast('You are signed out.') }

/* ---------- footer: on every page ---------- */
export function Footer() {
  const me = useMe()
  const holder = me?.role === 'POLICY_HOLDER'
  return (
    <footer className="foot">
      <div className="foot-pic"><img src={coast} alt="" />
        <div className="wrap"><h2>{holder ? `${me.name.split(' ')[0]}, is there anything else to protect?` : 'Find the cover that fits your life.'}</h2><div className="row"><a className="btn sun" href="#plans">See all insurance plans</a><a className="btn white" href="#quote">Get a quote</a></div></div>
      </div>
      <div className="foot-cats"><div className="wrap">{CATEGORIES.map((c) => <a key={c.id} href={'#plans-' + c.id} style={{ '--c': c.color }}><Icon name={c.id} size={26} />{c.name}</a>)}</div></div>
      <div className="wrap foot-main">
        <div className="foot-brand">
          <Logo />
          <p>Insurance for health, life, motor, home, travel and business, with claims you can follow step by step.</p>
          {me && <div className="foot-me"><Avatar name={me.name} /><p>Signed in as<b>{me.name}</b></p><button onClick={signOut}>Sign out</button></div>}
        </div>
        <div><h3>Insurance plans</h3><ul>{CATEGORIES.map((c) => <li key={c.id}><a href={'#plans-' + c.id}>{c.name} insurance</a></li>)}<li><a href="#compare">Compare plans</a></li></ul></div>
        <div><h3>Company</h3><ul><li><a href="#home">Home</a></li><li><a href="#about">About us</a></li><li><a href="#contact">Contact us</a></li><li><a href="#privacy">Privacy policy</a></li><li><a href="#terms">Terms and conditions</a></li></ul></div>
        <div><h3>{me ? 'Your account' : 'Account'}</h3><ul>{me
          ? <><li><a href="#dashboard">Dashboard</a></li><li><a href="#claims">{holder ? 'My claims' : 'Claims'}</a></li>{holder && <><li><a href="#file-claim">File a claim</a></li><li><a href="#policies">My policies</a></li></>}<li><a href="#profile">My profile</a></li></>
          : <><li><a href="#login">Sign in</a></li><li><a href="#register">Create an account</a></li><li><a href="#quote">Get a quote</a></li></>}</ul></div>
        <div><h3>Talk to us</h3><address>Hyderabad, Telangana, India<br />help@revanthassure.example<br />1800 000 0000<br />Mon to Sat, 9 am to 6 pm</address><small>Sample contact details</small></div>
      </div>
      <div className="wrap foot-end"><p>© {new Date().getFullYear()} RevanthAssure. Products and prices are samples.</p><a href="#privacy">Privacy policy</a><a href="#terms">Terms and conditions</a></div>
    </footer>
  )
}

/* ---------- signed-in layout ---------- */
const MENUS = {
  POLICY_HOLDER: [['dashboard', 'Dashboard', 'grid'], ['policies', 'My policies', 'policy'], ['applications', 'Applications', 'doc'], ['apply', 'Apply for a policy', 'plus'], ['claims', 'My claims', 'claim'], ['file-claim', 'File a claim', 'plus'], ['documents', 'Documents', 'doc'], ['payments', 'Payments', 'pay'], ['notifications', 'Notifications', 'bell'], ['profile', 'My profile', 'user']],
  CLAIMS_OFFICER: [['dashboard', 'Overview', 'grid'], ['claims', 'Claims', 'claim'], ['applications', 'Applications', 'policy'], ['documents', 'Documents to check', 'doc'], ['customers', 'Customers', 'users'], ['policies', 'Policies', 'stamp'], ['messages', 'Messages', 'log'], ['notifications', 'Notifications', 'bell'], ['profile', 'My profile', 'user']],
  CLAIMS_MANAGER: [['dashboard', 'Dashboard', 'grid'], ['approvals', 'Pending approvals', 'stamp'], ['claims', 'All claims', 'claim'], ['applications', 'Applications', 'doc'], ['documents', 'Documents to check', 'doc'], ['policies', 'All policies', 'policy'], ['customers', 'Customers', 'users'], ['officers', 'Officers', 'users'], ['reports', 'Reports', 'chart'], ['audit', 'Audit log', 'log'], ['messages', 'Messages', 'doc'], ['notifications', 'Notifications', 'bell'], ['profile', 'My profile', 'user']],
  AUDITOR: [['dashboard', 'Overview', 'grid'], ['reports', 'Reports', 'chart'], ['audit', 'Audit log', 'log'], ['claims', 'All claims', 'claim'], ['policies', 'All policies', 'policy'], ['notifications', 'Notifications', 'bell'], ['profile', 'My profile', 'user']],
}
export function Portal({ page, children }) {
  const me = useMe()
  const at = { claim: 'claims', policy: 'policies' }[page] || page
  const nav = useRef(null)
  useEffect(() => { const n = nav.current, a = n?.querySelector('[aria-current]'); if (a) n.scrollLeft = a.offsetLeft - 40 }, [page])
  return (
    <div className={`portal ${me.role}`}>
      <div className="wrap portal-grid">
        <nav className="side" ref={nav} aria-label="Account">{MENUS[me.role].map(([to, t, i]) => <a key={to} href={'#' + to} aria-current={at === to ? 'page' : undefined}><Icon name={i} size={20} />{t}</a>)}<button onClick={signOut}><Icon name="out" size={20} />Sign out</button></nav>
        <div className="work">{children}</div>
      </div>
    </div>
  )
}
