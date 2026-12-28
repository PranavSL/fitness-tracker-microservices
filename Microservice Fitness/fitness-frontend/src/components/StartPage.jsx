import { Alert, Button, Container, Stack, Typography } from '@mui/material'

const StartPage = ({ onLogin, loading, error }) => (
  <Container component="main" maxWidth="sm" sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center' }}>
    <Stack spacing={3} sx={{ alignItems: 'flex-start', py: 6 }}>
      <Typography variant="h1">Fitness Tracker</Typography>
      <Typography sx={{ fontSize: '1.125rem', color: 'text.secondary', maxWidth: '46ch' }}>
        Log your workouts and get AI feedback on each one: what went well, what to improve, and what to do next.
      </Typography>
      {error && <Alert severity="error">Sign-in didn’t complete: {error}</Alert>}
      <Button variant="contained" size="large" onClick={onLogin} loading={loading}>
        Sign in
      </Button>
    </Stack>
  </Container>
)

export default StartPage
