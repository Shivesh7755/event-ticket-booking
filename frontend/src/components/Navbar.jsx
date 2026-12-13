import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

const linkClass = ({ isActive }) =>
  `rounded-lg px-3 py-2 text-sm font-semibold transition ${
    isActive ? 'bg-indigo-50 text-indigo-700' : 'text-slate-600 hover:bg-slate-100'
  }`

export default function Navbar() {
  const { user, isAuthenticated, isAdmin, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  return (
    <header className="sticky top-0 z-30 border-b border-slate-200/80 bg-white/90 backdrop-blur">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3">
        <Link to="/" className="flex items-center gap-2 font-display text-lg font-extrabold text-slate-900">
          <img src="/ticket.svg" alt="" className="h-7 w-7" />
          Eventually
        </Link>

        {isAuthenticated ? (
          <nav className="flex flex-wrap items-center gap-1" aria-label="Main">
            <NavLink to="/" end className={linkClass}>Events</NavLink>
            <NavLink to="/bookings" className={linkClass}>My Bookings</NavLink>
            {isAdmin && <NavLink to="/admin" className={linkClass}>Admin</NavLink>}
            <span className="mx-2 hidden h-6 w-px bg-slate-200 sm:block" />
            <span className="hidden text-sm text-slate-600 sm:inline">
              {user.name}
              {isAdmin && <span className="ml-2 rounded-full bg-violet-100 px-2 py-0.5 text-xs font-semibold text-violet-700">Admin</span>}
            </span>
            <button type="button" className="btn-secondary !px-3 !py-2" onClick={handleLogout}>
              Log out
            </button>
          </nav>
        ) : (
          <nav className="flex items-center gap-2" aria-label="Main">
            <NavLink to="/login" className={linkClass}>Log in</NavLink>
            <Link to="/register" className="btn-primary !py-2">Sign up</Link>
          </nav>
        )}
      </div>
    </header>
  )
}
