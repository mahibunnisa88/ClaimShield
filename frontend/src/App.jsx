import { useEffect } from 'react'
import { useMe, useStore, start, refreshSoon } from './store.js'
import { useRoute, go } from './router.js'
import { Header, Footer, Portal, Toast, Empty } from './components.jsx'
import * as Pub from './pages/Public.jsx'
import * as Auth from './pages/Auth.jsx'
import * as Cus from './pages/Customer.jsx'
import * as Staff from './pages/Staff.jsx'

const HOLDER = ['POLICY_HOLDER'], CLAIMS = ['CLAIMS_OFFICER', 'CLAIMS_MANAGER'], MANAGER = ['CLAIMS_MANAGER'], VIEWER = ['CLAIMS_MANAGER', 'AUDITOR'], STAFF = [...CLAIMS, 'AUDITOR'], ALL = [...HOLDER, ...STAFF]

/* Open to everyone */
const PUBLIC = { home: Pub.Home, plans: Pub.Plans, plan: Pub.PlanDetails, compare: Pub.Compare, quote: Pub.Quote, about: Pub.About, contact: Pub.Contact, privacy: Pub.Privacy, terms: Pub.Terms, login: Auth.Login, register: Auth.Register, forgot: Auth.Forgot }

/* Needs sign-in: [customer screen, staff screen, roles] */
const PRIVATE = {
  dashboard: [Cus.Dashboard, Staff.Dashboard, ALL],
  policies: [Cus.Policies, Staff.Policies, ALL],
  policy: [Cus.PolicyView, Staff.PolicyView, ALL],
  claims: [Cus.Claims, Staff.Claims, ALL],
  claim: [Cus.ClaimView, Staff.ClaimReview, ALL],
  applications: [Cus.Applications, Staff.Applications, [...HOLDER, ...CLAIMS]],
  apply: [Cus.Apply, null, HOLDER],
  'file-claim': [Cus.FileClaim, null, HOLDER],
  documents: [Cus.Documents, Staff.Documents, [...HOLDER, ...CLAIMS]],
  payments: [Cus.Payments, null, HOLDER],
  customers: [null, Staff.Customers, CLAIMS],
  approvals: [null, Staff.Approvals, MANAGER],
  officers: [null, Staff.Officers, MANAGER],
  reports: [null, Staff.Reports, VIEWER],
  audit: [null, Staff.Audit, VIEWER],
  messages: [null, Staff.Messages, CLAIMS],
  notifications: [Cus.Notifications, Cus.Notifications, ALL],
  profile: [Cus.Profile, Cus.Profile, ALL],
}

export default function App() {
  const { page, arg, hash } = useRoute()
  const me = useMe(), { ready, offline } = useStore()
  const secured = PRIVATE[page]

  useEffect(() => { start() }, [])
  useEffect(() => { window.scrollTo(0, 0); refreshSoon() }, [hash])
  useEffect(() => { addEventListener('focus', refreshSoon); return () => removeEventListener('focus', refreshSoon) }, [])
  useEffect(() => { if (ready && secured && !me) go('login', hash) }, [ready, secured, me, hash])

  if (!ready) return <div className="boot">{offline ? <div className="empty"><h1>The server is not answering</h1><p>Start the backend, then try again. The README explains how.</p><button className="btn" onClick={start}>Try again</button></div> : <p role="status">Opening RevanthAssure</p>}</div>

  let body
  if (secured) {
    if (!me) body = null
    else {
      const Screen = secured[me.role === 'POLICY_HOLDER' ? 0 : 1]
      body = <Portal page={page}>{Screen && secured[2].includes(me.role) ? <Screen key={hash} arg={arg} me={me} /> : <Empty title="This page is not part of your role" text="Your account does not have access to it." to="dashboard" action="Go to dashboard" />}</Portal>
    }
  } else {
    const Screen = PUBLIC[page] || Pub.NotFound
    body = <Screen key={page === 'plans' ? page : hash} arg={arg} me={me} />
  }
  return (
    <>
      <a className="skip" href="#main" onClick={(e) => { e.preventDefault(); document.getElementById('main').focus() }}>Skip to content</a>
      <Header page={page} />
      <main id="main" tabIndex={-1}>{body}</main>
      <Footer />
      <Toast />
    </>
  )
}
