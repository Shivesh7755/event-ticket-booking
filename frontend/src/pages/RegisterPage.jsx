import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import AuthLayout from '../components/AuthLayout'
import { useAuth } from '../context/AuthContext'

export default function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [busy, setBusy] = useState(false)
  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }))

  const submit = async (e) => {
    e.preventDefault()
    setBusy(true)
    setError('')
    setFieldErrors({})
    try {
      await register(form.name, form.email, form.password)
      navigate('/')
    } catch (err) {
      setFieldErrors(err.fieldErrors ?? {})
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  const hasFieldErrors = Object.keys(fieldErrors).length > 0

  return (
    <AuthLayout title="Create your account" subtitle="It takes a few seconds. Then you can book tickets.">
      <form onSubmit={submit} className="space-y-4">
        <div>
          <label htmlFor="name" className="label">Name</label>
          <input id="name" required maxLength={100} autoComplete="name" className="input" value={form.name} onChange={set('name')} />
          {fieldErrors.name && <p className="field-error">{fieldErrors.name}</p>}
        </div>
        <div>
          <label htmlFor="email" className="label">Email</label>
          <input id="email" type="email" required autoComplete="email" className="input" value={form.email} onChange={set('email')} />
          {fieldErrors.email && <p className="field-error">{fieldErrors.email}</p>}
        </div>
        <div>
          <label htmlFor="password" className="label">Password</label>
          <input id="password" type="password" required minLength={8} maxLength={72} autoComplete="new-password"
                 className="input" value={form.password} onChange={set('password')} />
          <p className="mt-1 text-xs text-slate-500">At least 8 characters.</p>
          {fieldErrors.password && <p className="field-error">{fieldErrors.password}</p>}
        </div>
        {error && !hasFieldErrors && (
          <p role="alert" className="rounded-xl bg-rose-50 px-3 py-2 text-sm font-medium text-rose-700">{error}</p>
        )}
        <button type="submit" className="btn-primary w-full" disabled={busy}>Create account</button>
      </form>
      <p className="mt-6 text-center text-sm text-slate-600">
        Already registered?{' '}
        <Link to="/login" className="font-semibold text-indigo-600 hover:underline">Log in</Link>
      </p>
    </AuthLayout>
  )
}
