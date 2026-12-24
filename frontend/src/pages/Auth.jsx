import { useState } from 'react'
import { login, register, forgotPassword, resetPassword, today } from '../store.js'
import { Field, Icon, toast, useDraft, attempt } from '../components.jsx'
import { go, takeNext, hasNext } from '../router.js'
import pic from '../images/login.jpg'

const Side = ({ title, text }) => <div className="auth-pic"><img src={pic} alt="" /><div><h2>{title}</h2><p>{text}</p></div></div>
export function Password({ id, label, value, onChange, error, hint, auto }) {
  const [show, setShow] = useState(false)
  return <Field label={label} error={error} hint={hint}><span className="pw"><input id={id} type={show ? 'text' : 'password'} required autoComplete={auto} value={value} onChange={(e) => onChange(e.target.value)} /><button type="button" onClick={() => setShow(!show)}>{show ? 'Hide' : 'Show'}</button></span></Field>
}
const DEMOS = [['holder1', 'Ravi Kumar', 'Policy holder'], ['officer2', 'Meera Joshi', 'Claims officer'], ['manager1', 'Kavitha Rao', 'Claims manager'], ['auditor1', 'Suresh Iyer', 'Auditor']]
let justRegistered = ''

export function Login() {
  const [id, setId] = useState(justRegistered), [pw, setPw] = useState(''), [err, setErr] = useState('')
  const enter = async (a, b) => { setErr(''); await attempt(async () => { try { const u = await login(a, b); justRegistered = ''; go(takeNext() || 'home'); toast(`Welcome, ${u.name}.`) } catch (e) { setErr(e.message) } }) }
  return <div className="auth">
    <Side title="Good to see you." text="Your policies, claims and documents are waiting where you left them." />
    <div className="auth-form"><form onSubmit={(e) => { e.preventDefault(); enter(id, pw) }}>
      <h1>Sign in</h1>
      {hasNext() && <p className="hintbar">Sign in to continue to that page.</p>}
      <Field label="Email or username"><input id="l-id" required autoComplete="username" value={id} onChange={(e) => setId(e.target.value)} /></Field>
      <Password id="l-pw" label="Password" value={pw} onChange={setPw} auto="current-password" error={err} />
      <div className="head slim"><span className="tiny">You stay signed in on this browser.</span><a href="#forgot">Forgot password?</a></div>
      <button className="btn big">Sign in</button>
      <p>New here? <a href="#register">Create an account</a></p>
    </form>
      {import.meta.env.VITE_DEMO_LOGINS !== 'false' && <div className="demos"><h2>Try a demo account</h2><p className="tiny">Each role sees different screens. Password for all: Password@123</p>{DEMOS.map(([u, n, r]) => <button key={u} onClick={() => enter(u, 'Password@123')}><Icon name="user" size={20} /><b>{n}</b><span>{r}</span></button>)}</div>}
    </div>
  </div>
}

export function Register() {
  const [f, set, clear] = useDraft('register', { name: '', email: '', phone: '', dob: '', address: '' })
  const [pw, setPw] = useState(''), [pw2, setPw2] = useState(''), [ok, setOk] = useState(false), [err, setErr] = useState({})
  const submit = async (e) => {
    e.preventDefault()
    const x = {}
    if (!/^\d{10}$/.test(f.phone)) x.phone = 'Enter a 10-digit mobile number.'
    if (f.dob > today()) x.dob = 'The date of birth cannot be in the future.'
    if (!/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/.test(pw)) x.pw = 'Use 8 or more characters with a capital letter, a small letter and a number.'
    if (pw !== pw2) x.pw2 = 'The two passwords do not match.'
    setErr(x)
    if (Object.keys(x).length) return
    if (await attempt(() => register({ ...f, password: pw }), 'Your account is ready. Sign in to open it.')) { justRegistered = f.email.trim().toLowerCase(); clear(); go('login') }
  }
  const on = (k) => ({ id: 'r-' + k, value: f[k], onChange: (e) => set({ [k]: e.target.value }), required: true })
  return <div className="auth">
    <Side title="One account for every policy." text="Apply for cover, file a claim and follow it to the end." />
    <div className="auth-form"><form onSubmit={submit}>
      <h1>Create an account</h1>
      <div className="cols"><Field label="Full name"><input {...on('name')} autoComplete="name" /></Field><Field label="Email" error={err.email}><input {...on('email')} type="email" autoComplete="email" /></Field><Field label="Mobile number" error={err.phone}><input {...on('phone')} type="tel" inputMode="numeric" autoComplete="tel-national" /></Field><Field label="Date of birth" error={err.dob}><input {...on('dob')} type="date" /></Field></div>
      <Field label="Address"><input {...on('address')} autoComplete="street-address" /></Field>
      <div className="cols"><Password id="r-pw" label="Password" value={pw} onChange={setPw} auto="new-password" error={err.pw} /><Password id="r-pw2" label="Confirm password" value={pw2} onChange={setPw2} auto="new-password" error={err.pw2} /></div>
      <label className="check"><input id="r-ok" type="checkbox" required checked={ok} onChange={(e) => setOk(e.target.checked)} /><span>I accept the <a href="#terms">terms and conditions</a></span></label>
      <button className="btn big">Create account</button>
      <p>Already have an account? <a href="#login">Sign in</a></p>
    </form></div>
  </div>
}
export const RULE = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,72}$/
export const RULE_TEXT = 'Use 8 or more characters with a capital letter, a small letter and a number.'
export function Forgot() {
  const [step, setStep] = useState(1), [email, setEmail] = useState(''), [code, setCode] = useState(''), [pw, setPw] = useState(''), [err, setErr] = useState('')
  const ask = async (e) => { e.preventDefault(); if (await attempt(() => forgotPassword(email))) setStep(2) }
  const change = async (e) => {
    e.preventDefault()
    if (!RULE.test(pw)) return setErr(RULE_TEXT)
    setErr('')
    if (await attempt(() => resetPassword(email, code, pw), 'Your password is changed. Sign in with the new one.')) { justRegistered = email.trim(); go('login') }
  }
  return <div className="auth"><Side title="It happens." text="We will help you back in." /><div className="auth-form">{step === 1
    ? <form onSubmit={ask}><h1>Reset password</h1><Field label="Your account email"><input id="f-email" type="email" required autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} /></Field><button className="btn big">Send reset code</button><p><a href="#login">Back to sign in</a></p></form>
    : <form onSubmit={change}><h1>Enter the code</h1><p className="hintbar">If {email} has an account, a 6-digit code was sent to it. The code works for 15 minutes.</p><Field label="6-digit code"><input id="f-code" required inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" title="6 digits" value={code} onChange={(e) => setCode(e.target.value)} /></Field><Password id="f-pw" label="New password" value={pw} onChange={setPw} auto="new-password" error={err} /><button className="btn big">Change password</button><p><button type="button" className="aslink" onClick={() => setStep(1)}>Send a new code</button></p></form>}</div></div>
}
