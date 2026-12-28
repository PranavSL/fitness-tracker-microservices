import { useContext, useEffect } from 'react'
import { AuthContext } from 'react-oauth2-code-pkce'
import { useDispatch, useSelector } from 'react-redux'
import { BrowserRouter, Link, Navigate, NavLink, Route, Routes } from 'react-router'
import { AppBar, Box, Button, Container, Toolbar, Typography } from '@mui/material'

import ActivitiesPage from './components/ActivitiesPage'
import ActivityDetail from './components/ActivityDetail'
import FoodPage from './components/FoodPage'
import StartPage from './components/StartPage'
import TodayPage from './components/TodayPage'
import { logout, setCredentials } from './store/authSlice'

const NAV = [
  { to: '/today', label: 'Today' },
  { to: '/activities', label: 'Activities' },
  { to: '/food', label: 'Food' },
]

const navLinkStyle = {
  color: 'text.secondary',
  minWidth: 0,
  '&.active': { color: 'text.primary', textDecoration: 'underline', textDecorationThickness: 2, textUnderlineOffset: 6 },
}

function App() {
  const { token, tokenData, logIn, logOut, error, loginInProgress } = useContext(AuthContext)
  const dispatch = useDispatch()
  const { token: storedToken, user } = useSelector((state) => state.auth)

  useEffect(() => {
    if (token && tokenData) {
      dispatch(setCredentials({ token, user: tokenData }))
    }
  }, [token, tokenData, dispatch])

  const handleLogout = () => {
    dispatch(logout())
    logOut()
  }

  if (!token) {
    return <StartPage onLogin={() => logIn()} loading={loginInProgress} error={error} />
  }

  // Wait until the token is stored, otherwise the first API call goes out without it.
  if (!storedToken) return null

  return (
    <BrowserRouter>
      <AppBar position="static" color="transparent" elevation={0} sx={{ bgcolor: 'background.paper', borderBottom: 1, borderColor: 'divider' }}>
        <Container maxWidth="md">
          <Toolbar disableGutters>
            <Typography component={Link} to="/today" variant="h3" noWrap sx={{ color: 'text.primary', textDecoration: 'none', mr: 3, display: { xs: 'none', sm: 'block' } }}>
              Fitness Tracker
            </Typography>
            <Box component="nav" aria-label="Main" sx={{ display: 'flex', gap: 0.5, flexGrow: 1, ml: { xs: -1, sm: 0 } }}>
              {NAV.map(({ to, label }) => (
                <Button key={to} component={NavLink} to={to} sx={navLinkStyle}>{label}</Button>
              ))}
            </Box>
            <Typography color="text.secondary" noWrap sx={{ mr: 2, display: { xs: 'none', sm: 'block' } }}>
              {user?.name ?? user?.preferred_username}
            </Typography>
            <Button color="inherit" onClick={handleLogout}>Sign out</Button>
          </Toolbar>
        </Container>
      </AppBar>
      <Box component="main">
        <Container maxWidth="md" sx={{ py: { xs: 3, sm: 5 } }}>
          <Routes>
            <Route path="/activities" element={<ActivitiesPage />} />
            <Route path="/activities/:id" element={<ActivityDetail />} />
            <Route path="/today" element={<TodayPage />} />
            <Route path="/food" element={<FoodPage />} />
            <Route path="*" element={<Navigate to="/today" replace />} />
          </Routes>
        </Container>
      </Box>
    </BrowserRouter>
  )
}

export default App
