import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { api } from '../lib/api'
import { session } from '../lib/session'

const AuthContext = createContext(null)

/** Holds who is logged in (and their JWT) for the whole app. */
export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(() => session.load())

  const logout = useCallback(() => {
    session.clear()
    setAuth(null)
  }, [])

  // If the backend ever rejects our token (for example it expired), log the user out.
  useEffect(() => {
    api.setUnauthorizedHandler(logout)
  }, [logout])

  const authenticate = useCallback(async (request) => {
    const result = await request
    session.save(result)
    setAuth(result)
    return result.user
  }, [])

  const value = useMemo(
    () => ({
      user: auth?.user ?? null,
      isAuthenticated: Boolean(auth?.token),
      isAdmin: auth?.user?.role === 'ADMIN',
      login: (email, password) => authenticate(api.login(email, password)),
      register: (name, email, password) => authenticate(api.register(name, email, password)),
      logout,
    }),
    [auth, authenticate, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used inside <AuthProvider>')
  return context
}
