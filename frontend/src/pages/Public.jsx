import { useEffect, useMemo, useState } from 'react'
import { useStore, rupees, shortRupees, quote, toggleCompare, policyStatus, sendMessage, OFFICER_LIMIT } from '../store.js'
import { CATEGORIES, PLANS, FAQS, cat, planById } from '../data.js'
import { Icon, Photo, PlanCard, Field, Facts, Empty, useDraft, attempt } from '../components.jsx'
import { go } from '../router.js'
import about from '../images/about.jpg'
import contact from '../images/contact.jpg'
import team from '../images/business2.jpg'

/* ---------- home ---------- */
const ORDER = ['motor', 'health', 'travel', 'life', 'home', 'business']
const still = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches

function Hero({ me }) {
  const s = useStore()
  const [i, setI] = useState(0), [run, setRun] = useState(() => !still()), [past, setPast] = useState(null)
  const c = cat(ORDER[i]), p = PLANS.find((x) => x.category === c.id)
  const show = (n) => { if (n === i) return; setPast(cat(ORDER[i])); setI(n) }
  useEffect(() => { if (!run) return; const t = setTimeout(() => show((i + 1) % 6), 5000); return () => clearTimeout(t) })
  const tilt = (e) => { if (e.pointerType !== 'mouse' || still()) return; const r = e.currentTarget.getBoundingClientRect(); e.currentTarget.style.setProperty('--x', ((e.clientX - r.left) / r.width - 0.5).toFixed(3)); e.currentTarget.style.setProperty('--y', ((e.clientY - r.top) / r.height - 0.5).toFixed(3)) }
  const holder = me?.role === 'POLICY_HOLDER'
  const active = holder ? s.policies.filter((x) => x.holder === me.username && policyStatus(x) === 'ACTIVE').length : 0
  const openClaims = s.claims.filter((x) => !['SETTLED', 'REJECTED'].includes(x.status) && (!holder || x.by === me.username)).length
  return (
    <section className="hero" style={{ '--c': c.color }} onPointerMove={tilt}>
      <div className="wrap">
        <div className="hero-text">
          {me ? <>
            <h1>Welcome back, {me.name}.</h1>
            <p>{holder && !active && !openClaims ? 'Your account is ready. Choose your first policy to get started.' : holder ? `You have ${active} active ${active === 1 ? 'policy' : 'policies'} and ${openClaims} open ${openClaims === 1 ? 'claim' : 'claims'}.` : `${openClaims} ${openClaims === 1 ? 'claim is' : 'claims are'} open right now.`}</p>
            <div className="row"><a className="btn big" href={!holder ? '#claims' : active ? '#file-claim' : '#apply'}>{!holder ? 'Open claims' : active ? 'File a claim' : 'Apply for a policy'}</a><a className="btn big white" href={holder ? '#policies' : '#dashboard'}>{holder ? 'View my policies' : 'Go to dashboard'}</a></div>
          </> : <>
            <h1><span>Secure Your Future.</span> <span>Protect What Matters.</span></h1>
            <p>Health, life, motor, home, travel and business cover in one place. Compare plans now, and follow every claim step by step once you are a member.</p>
            <div className="row"><a className="btn big" href="#plans">Explore policies</a><a className="btn big white" href="#quote">Get a quote</a></div>
          </>}
          <div className="picks" role="group" aria-label="Show a type of insurance">
            {ORDER.map((id, n) => <button key={id} aria-pressed={n === i} onClick={() => { setRun(false); show(n) }}><Icon name={id} size={20} />{cat(id).name}</button>)}
            <button className="stop" aria-label={run ? 'Pause the pictures' : 'Play the pictures'} onClick={() => setRun(!run)}><Icon name={run ? 'pause' : 'play'} size={18} /></button>
          </div>
        </div>
        <div className="shield">
          <i aria-hidden="true" />
          <div className="shield-in">
            {past && past.id !== c.id && <img src={past.img} alt="" style={{ objectPosition: past.at }} />}
            <img key={c.id} className="now" src={c.img} alt={`${c.name} insurance`} style={{ objectPosition: c.at }} />
          </div>
          <a className="hero-card" href={'#plan-' + p.id}><small>{c.name} insurance</small><b>{p.name}</b><span>{shortRupees(p.cover)} cover from {rupees(p.premium)} a year</span></a>
        </div>
      </div>
      <svg className="wave" viewBox="0 0 1440 90" preserveAspectRatio="none" aria-hidden="true"><path fill="#fff" d="M0 60C240 100 480 0 760 30s460 60 680 10v50H0z" /></svg>
      <svg width="0" height="0" aria-hidden="true"><clipPath id="shield" clipPathUnits="objectBoundingBox"><path d="M.5 0C.66 .09 .83 .115 1 .115V.52C1 .77 .78 .93 .5 1C.22 .93 0 .77 0 .52V.115C.17 .115 .34 .09 .5 0Z" /></clipPath></svg>
    </section>
  )
}

const STEPS = [['Explore insurance', 'Look through twelve plans in six categories.'], ['Choose a policy', 'Compare up to three side by side, or get a quick quote.'], ['Complete the application', 'Three short steps. An officer checks it and issues your policy.'], ['Manage everything online', 'See your cover, renew, and file and follow claims.']]
const WHY = [['policy', 'Easy policy management', 'Cover, premium and expiry date for every policy on one screen.'], ['claim', 'Transparent claim process', 'You see each step, who acted and why.'], ['doc', 'Secure document management', 'Only you and claims staff can open your files. ID numbers stay masked.'], ['users', 'Dedicated customer support', 'Talk to a person from Monday to Saturday.']]
const SAMPLES = [['I could see that my claim had moved to a manager, and the reason was written there.', 'Motor customer'], ['Comparing three plans side by side made the choice simple.', 'Health customer'], ['Renewal took one click before our trip.', 'Travel customer']]

export function Home({ me }) {
  const top = [...PLANS].sort((a, b) => b.popular - a.popular).slice(0, 6)
  const slide = (d) => { const r = document.getElementById('rail'); r.scrollBy({ left: d * r.firstChild.offsetWidth, behavior: still() ? 'auto' : 'smooth' }) }
  return <>
    <Hero me={me} />
    <section className="wrap sec">
      <h2>What would you like to protect?</h2>
      <div className="mosaic">{CATEGORIES.map((c) => {
        const low = Math.min(...PLANS.filter((p) => p.category === c.id).map((p) => p.premium))
        return <a key={c.id} href={'#plans-' + c.id} className={'tile ' + c.id} style={{ '--c': c.color }}><Photo src={c.img} at={c.at} /><div><h3><Icon name={c.id} size={26} />{c.name} insurance</h3><p>{c.line}</p><span><b>From {rupees(low)} a year</b> View details</span></div></a>
      })}</div>
      <p className="tiny">Sample products and prices.</p>
    </section>
    <section className="how"><div className="wrap sec"><h2>From first look to full cover</h2><ol>{STEPS.map(([t, d]) => <li key={t}><h3>{t}</h3><p>{d}</p></li>)}</ol></div></section>
    <section className="wrap sec">
      <div className="head"><h2>Popular plans</h2><div className="row"><button className="arrow" aria-label="Previous plans" onClick={() => slide(-1)}><Icon name="down" /></button><button className="arrow next" aria-label="Next plans" onClick={() => slide(1)}><Icon name="down" /></button><a className="btn line" href="#plans">See all plans</a></div></div>
      <div className="rail" id="rail" tabIndex={0} role="region" aria-label="Popular plans">{top.map((p) => <PlanCard key={p.id} p={p} />)}</div>
    </section>
    <section className="why"><div className="wrap sec"><Photo src={team} alt="Colleagues with laptops around a table" /><div><h2>Why choose RevanthAssure?</h2><ul>{WHY.map(([i, t, d]) => <li key={t}><Icon name={i} size={28} /><div><h3>{t}</h3><p>{d}</p></div></li>)}</ul></div></div></section>
    <section className="wrap sec two">
      <div><h2>Questions people ask</h2>{FAQS.map(([q, a], i) => <details key={q} open={i === 0}><summary>{q}<Icon name="down" size={20} /></summary><p>{a}</p></details>)}</div>
      <div className="voices"><h2>What members could say</h2>{SAMPLES.map(([t, w]) => <blockquote key={w}><p>{t}</p><footer>{w}, sample text</footer></blockquote>)}<p className="tiny">These are placeholders. Replace them with real customer feedback.</p></div>
    </section>
  </>
}

/* ---------- plans ---------- */
const SORTS = { popular: ['Most popular', (a, b) => b.popular - a.popular], premium: ['Lowest premium', (a, b) => a.premium - b.premium], cover: ['Highest cover', (a, b) => b.cover - a.cover] }
export function Plans({ arg }) {
  const { compare } = useStore()
  const [q, setQ] = useState(''), [sort, setSort] = useState('popular'), [max, setMax] = useState(30000), [cover, setCover] = useState(0), [term, setTerm] = useState(''), [age, setAge] = useState('')
  const c = CATEGORIES.find((x) => x.id === arg)
  const list = useMemo(() => PLANS.filter((p) => (!c || p.category === c.id) && p.premium <= max && p.cover >= cover && (!term || (term === '1' ? p.years === 1 : p.years > 1)) && (!age || (+age >= p.age[0] && +age <= p.age[1])) && `${p.name} ${p.desc} ${p.category} ${p.benefits.join(" ")}`.toLowerCase().includes(q.trim().toLowerCase())).sort(SORTS[sort][1]), [c, q, sort, max, cover, term, age])
  const clear = () => { setQ(''); setMax(30000); setCover(0); setTerm(''); setAge(''); go('plans') }
  return <>
    <section className="band" style={{ '--c': c?.color || '#9CCFFF' }}><div className="wrap"><div><h1>{c ? `${c.name} insurance plans` : 'Explore insurance plans'}</h1><p>{c?.line || 'Twelve plans in six categories. Filter by budget, cover and age, then compare.'}</p></div>{c && <img src={c.img} alt="" style={{ objectPosition: c.at }} />}</div></section>
    <div className="wrap sec shop">
      <form className="filters" onSubmit={(e) => e.preventDefault()}>
        <Field label="Search insurance policies"><input id="plan-search" type="search" value={q} onChange={(e) => setQ(e.target.value)} placeholder="Theft, hospital, passport" /></Field>
        <Field label={`Premium up to ${rupees(max)} a year`}><input id="plan-max" type="range" min="600" max="30000" step="100" value={max} onChange={(e) => setMax(+e.target.value)} /></Field>
        <Field label="Cover of at least"><select id="plan-cover" value={cover} onChange={(e) => setCover(+e.target.value)}><option value="0">Any amount</option><option value="500000">₹5 lakh</option><option value="2000000">₹20 lakh</option><option value="5000000">₹50 lakh</option></select></Field>
        <Field label="Policy term"><select id="plan-term" value={term} onChange={(e) => setTerm(e.target.value)}><option value="">Any term</option><option value="1">1 year</option><option value="2">Longer than 1 year</option></select></Field>
        <Field label="Your age" hint="Shows only plans you can apply for"><input id="plan-age" type="number" min="1" max="99" inputMode="numeric" value={age} onChange={(e) => setAge(e.target.value)} /></Field>
        <button type="button" className="btn line" onClick={clear}>Clear filters</button>
      </form>
      <div>
        <div className="chips"><a href="#plans" aria-current={!c || undefined}>All</a>{CATEGORIES.map((x) => <a key={x.id} href={'#plans-' + x.id} aria-current={c === x || undefined} style={{ '--c': x.color }}><Icon name={x.id} size={18} />{x.name}</a>)}</div>
        <div className="head slim"><p aria-live="polite">{list.length} {list.length === 1 ? 'plan' : 'plans'}. Sample prices.</p><label className="sort">Sort by <select id="plan-sort" value={sort} onChange={(e) => setSort(e.target.value)}>{Object.entries(SORTS).map(([k, [t]]) => <option key={k} value={k}>{t}</option>)}</select></label></div>
        {list.length ? <div className="plans">{list.map((p) => <PlanCard key={p.id} p={p} />)}</div> : <div className="empty"><h2>No plan matches these filters</h2><p>Raise the premium limit or lower the cover amount.</p><button className="btn" onClick={clear}>Clear filters</button></div>}
      </div>
    </div>
    {compare.length > 0 && <div className="tray"><div className="wrap"><p>{compare.map((x) => planById(x).name).join(', ')}</p><a className="btn sun" href="#compare">Compare {compare.length}</a></div></div>}
  </>
}

export function PlanDetails({ arg, me }) {
  const p = planById(arg), onList = useStore().compare.includes(arg)
  if (!p) return <NotFound />
  const c = cat(p.category)
  const apply = () => go(me ? 'apply-' + p.id : 'login', me ? '' : 'apply-' + p.id)
  const List = ({ t, items, no }) => <section><h2>{t}</h2><ul className={no ? 'ticks no' : 'ticks'}>{items.map((x) => <li key={x}><Icon name={no ? 'close' : 'check'} size={20} />{x}</li>)}</ul></section>
  return <>
    <section className="band tall" style={{ '--c': c.color }}><div className="wrap"><div><a className="back" href={'#plans-' + c.id}>All {c.name.toLowerCase()} plans</a><h1>{p.name}</h1><p>{p.desc}</p></div><img src={p.img} alt="" style={{ objectPosition: p.at }} /></div></section>
    <div className="wrap sec detail">
      <div className="detail-body"><List t="What is covered" items={p.benefits} /><List t="What is not covered" items={p.exclusions} no /><List t="Documents you need" items={p.docs} /><List t="When you claim" items={p.conditions} /></div>
      <aside className="buy" style={{ '--s': c.soft }}>
        <p className="price">{rupees(p.premium)}<small> a year, sample price</small></p>
        <Facts rows={[['Cover', rupees(p.cover)], ['Term', `${p.years} ${p.years > 1 ? 'years' : 'year'}`], ['Who can apply', `Age ${p.age[0]} to ${p.age[1]}`]]} />
        {me && me.role !== 'POLICY_HOLDER' ? <p>Staff accounts cannot apply for a policy.</p> : <button className="btn big" onClick={apply}>Apply now</button>}
        {!me && <p className="tiny">You will sign in or create an account first.</p>}
        <div className="row"><a className="btn line" href={'#quote-' + p.id}>Get a quote</a><button className="btn line" onClick={async () => { if (onList || await attempt(() => toggleCompare(p.id))) go('compare') }}>{onList ? 'See comparison' : 'Compare'}</button></div>
      </aside>
    </div>
  </>
}

export function Compare() {
  const list = useStore().compare.map(planById)
  const rows = [['Type', (p) => cat(p.category).name], ['Premium a year', (p) => rupees(p.premium)], ['Cover', (p) => shortRupees(p.cover)], ['Term', (p) => `${p.years} ${p.years > 1 ? 'years' : 'year'}`], ['Age', (p) => `${p.age[0]} to ${p.age[1]}`], ['Covered', (p) => <ul>{p.benefits.map((x) => <li key={x}>{x}</li>)}</ul>], ['Not covered', (p) => <ul>{p.exclusions.map((x) => <li key={x}>{x}</li>)}</ul>]]
  return <>
    <section className="band"><div className="wrap"><div><h1>Compare plans</h1><p>Up to three plans side by side.</p></div></div></section>
    <div className="wrap sec">{list.length ? <><div className="scroll" tabIndex={0} role="region" aria-label="Plan comparison"><table className="versus"><thead><tr><td />{list.map((p) => <th key={p.id} scope="col"><img src={p.img} alt="" style={{ objectPosition: p.at }} /><a href={'#plan-' + p.id}>{p.name}</a><button onClick={() => toggleCompare(p.id)}>Remove</button></th>)}</tr></thead><tbody>{rows.map(([t, f]) => <tr key={t}><th scope="row">{t}</th>{list.map((p) => <td key={p.id}>{f(p)}</td>)}</tr>)}</tbody></table></div><a className="btn line" href="#plans">Add another plan</a></> : <Empty title="No plans to compare yet" text="Choose Compare on any plan and it will appear here." to="plans" action="See insurance plans" />}</div>
  </>
}

export function Quote({ arg }) {
  const [f, set] = useDraft('quote', { plan: 'motor-shield', cover: 800000, age: 30 })
  useEffect(() => { const p = planById(arg); if (p) set({ plan: p.id, cover: p.cover }) }, [arg]) // eslint-disable-line
  const p = planById(f.plan) || PLANS[0], c = cat(p.category), ok = +f.age >= p.age[0] && +f.age <= p.age[1]
  return <>
    <section className="band" style={{ '--c': c.color }}><div className="wrap"><div><h1>Get a quote</h1><p>Move the slider and see a sample premium straight away.</p></div><img key={c.id} src={p.img} alt="" style={{ objectPosition: p.at }} /></div></section>
    <div className="wrap sec quote">
      <div>
        <Field label="Plan"><select id="q-plan" value={p.id} onChange={(e) => set({ plan: e.target.value, cover: planById(e.target.value).cover })}>{CATEGORIES.map((x) => <optgroup key={x.id} label={x.name}>{PLANS.filter((y) => y.category === x.id).map((y) => <option key={y.id} value={y.id}>{y.name}</option>)}</optgroup>)}</select></Field>
        <Field label={`Cover: ${rupees(f.cover)}`}><input id="q-cover" type="range" min={p.cover / 2} max={p.cover * 2} step={p.cover / 10} value={f.cover} onChange={(e) => set({ cover: +e.target.value })} /></Field>
        <Field label="Your age" error={ok ? '' : `This plan is for ages ${p.age[0]} to ${p.age[1]}.`}><input id="q-age" type="number" min="1" max="99" value={f.age} onChange={(e) => set({ age: e.target.value })} /></Field>
      </div>
      <div className="quote-out" style={{ '--c': c.color }}><p>Sample premium for {p.name}</p><strong>{ok ? rupees(quote(p.id, f.cover, +f.age)) : 'Not available'}</strong><p>{ok ? `a year for ${shortRupees(f.cover)} cover` : 'Change the age or choose another plan.'}</p><a className="btn big" href={'#plan-' + p.id}>View this plan</a></div>
    </div>
  </>
}

/* ---------- about, contact, legal ---------- */
export function About() {
  const [amt, setAmt] = useState(30000), mgr = amt > OFFICER_LIMIT
  return <>
    <section className="band" style={{ '--c': '#FFCB45' }}><div className="wrap"><div><h1>About RevanthAssure</h1><p>A general insurer that replaced claim emails and spreadsheets with one clear process.</p></div></div></section>
    <div className="wrap sec about"><Photo src={about} alt="Two people talking on a sofa in a bright room" /><div><h2>We started with the claim, not the sale</h2><p>Claims used to move through emails and spreadsheets. They were slow, two similar claims could get two different answers, and it was hard to show who had decided what.</p><p>Now every claim follows the same path. The rules are checked when you file it, two different people look at it, and every action is recorded with a name and a time.</p><Facts rows={[['Two people', 'The person who reviews a claim can never approve it'], ['Clear limits', `Above ${rupees(OFFICER_LIMIT)}, a manager must decide`], ['Full record', 'Auditors can see every change, including refused actions']]} /></div></div>
    <section className="path"><div className="wrap sec"><h2>Who decides a claim?</h2><Field label={`Claim amount: ${rupees(amt)}`}><input id="about-amt" type="range" min="5000" max="200000" step="5000" value={amt} onChange={(e) => setAmt(+e.target.value)} /></Field>
      <ol><li>Customer files the claim</li><li>An officer reviews it</li><li key={String(mgr)} className="who-decides">{mgr ? 'A claims manager decides' : 'A second officer or a manager decides'}</li><li>The claim is settled</li></ol></div></section>
  </>
}
export function Contact({ me }) {
  const [f, set, clear] = useDraft('contact', { name: me?.name || '', email: me?.email || '', topic: 'Choosing a plan', text: '' }), [sent, setSent] = useState(false)
  const send = async (e) => { e.preventDefault(); if (await attempt(() => sendMessage(f), 'Message sent.')) { clear(); setSent(true) } }
  return <>
    <section className="band" style={{ '--c': '#9CCFFF' }}><div className="wrap"><div><h1>Contact us</h1><p>Questions about a plan, an application or your account.</p></div></div></section>
    <div className="wrap sec contact">
      <Photo src={contact} alt="A person at a table in a dark blue room" />
      {sent ? <div className="empty"><h2>Thanks, {f.name.split(' ')[0]}</h2><p>Your message is with our team. We will reply to {f.email}.</p><button className="btn" onClick={() => { setSent(false); set({ text: '' }) }}>Write another</button></div>
        : <form onSubmit={send}><h2>Write to us</h2><Field label="Your name"><input id="c-name" required autoComplete="name" value={f.name} onChange={(e) => set({ name: e.target.value })} /></Field><Field label="Email"><input id="c-email" type="email" required autoComplete="email" value={f.email} onChange={(e) => set({ email: e.target.value })} /></Field><Field label="What is it about?"><select id="c-topic" value={f.topic} onChange={(e) => set({ topic: e.target.value })}>{['Choosing a plan', 'My application', 'My account', 'Something else'].map((x) => <option key={x}>{x}</option>)}</select></Field><Field label="Message"><textarea id="c-text" required rows={5} value={f.text} onChange={(e) => set({ text: e.target.value })} /></Field><button className="btn big">Send message</button></form>}
      <Facts rows={[['Office', 'Hyderabad, Telangana, India'], ['Email', 'help@revanthassure.example'], ['Phone', '1800 000 0000'], ['Hours', 'Mon to Sat, 9 am to 6 pm']]} />
    </div>
  </>
}
const Legal = ({ title, parts }) => <><section className="band"><div className="wrap"><div><h1>{title}</h1><p>Sample text. Have a lawyer write the final version.</p></div></div></section><div className="wrap sec legal">{parts.map(([t, d]) => <section key={t}><h2>{t}</h2><p>{d}</p></section>)}</div></>
export const Privacy = () => <Legal title="Privacy policy" parts={[['What we keep', 'Your profile, policies, claims and documents are stored in the RevanthAssure database. This browser keeps only your sign-in and compare list.'], ['Sensitive details', 'National ID and phone numbers are masked on staff screens. Only the last four characters are shown.'], ['Who can see your records', 'You see only your own policies and claims. Claims staff see the records they need to decide a claim.'], ['Correcting your data', 'Change your details in My profile. To ask for your data to be removed, use the Contact us page.']]} />
export const Terms = () => <Legal title="Terms and conditions" parts={[['Demo website', 'Plans, prices and accounts here are samples. Nothing on this site is an offer of insurance.'], ['Claims', 'A claim can be filed only on a policy that was active on the incident date, and only up to the remaining cover.'], ['Documents', 'Upload PDF or JPG files of up to 2 MB each. They cannot be added after a claim is closed.'], ['Your account', 'Keep your password private. Everything done from your account is recorded under your name.']]} />
export const NotFound = () => <div className="wrap sec"><Empty title="We could not find that page" text="The link may be old. The plans are all still here." to="plans" action="See insurance plans" /></div>
