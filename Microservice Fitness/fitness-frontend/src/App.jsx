import { useContext, useEffect } from 'react'
import { AuthContext } from 'react-oauth2-code-pkce'
import { useDispatch, useSelector } from 'react-redux'
import { BrowserRouter, Link, Navigate, Route, Routes } from 'react-router'
import { AppBar, Box, Button, Container, Toolbar, Typography } from '@mui/material'

import ActivitiesPage from './components/ActivitiesPage'
import ActivityDetail from './components/ActivityDetail'
import StartPage from './components/StartPage'
import { logout, setCredentials } from './store/authSlice'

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
            <Typography component={Link} to="/activities" variant="h3" sx={{ color: 'text.primary', textDecoration: 'none', flexGrow: 1 }}>
              Fitness Tracker
            </Typography>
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
            <Route path="*" element={<Navigate to="/activities" replace />} />
          </Routes>
        </Container>
      </Box>
    </BrowserRouter>
  )
}

export default App
