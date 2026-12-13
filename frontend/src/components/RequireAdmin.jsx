import { Navigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

/** Only administrators may see the page inside. (The backend enforces this too - this is just good UX.) */
export default function RequireAdmin({ children }) {
  const { isAuthenticated, isAdmin } = useAuth()
  if (!isAuthenticated) return <Navigate to="/login" replace />
  if (!isAdmin) {
    return (
      <div role="alert" className="mx-auto mt-16 max-w-md rounded-2xl bg-white p-8 text-center shadow-card">
        <h1 className="mb-2 text-xl font-bold text-slate-900">Administrator access required</h1>
        <p className="text-sm text-slate-600">Your account does not have permission to manage events.</p>
      </div>
    )
  }
  return children
}
