import { Navigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

/** Only logged-in users may see the page inside; everyone else goes to the login page. */
export default function RequireAuth({ children }) {
  const { isAuthenticated } = useAuth()
  return isAuthenticated ? children : <Navigate to="/login" replace />
}
