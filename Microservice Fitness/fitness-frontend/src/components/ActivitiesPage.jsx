import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router'
import { Alert, Box, Button, Skeleton, Stack, Typography } from '@mui/material'
import AddIcon from '@mui/icons-material/Add'

import { errorMessage, getActivities } from '../services/api'
import ActivityForm from './ActivityForm'
import ActivityList from './ActivityList'
import WeekSummary from './WeekSummary'

const ActivitiesPage = () => {
  const [activities, setActivities] = useState(null)
  const [error, setError] = useState(null)
  const [formOpen, setFormOpen] = useState(false)
  const navigate = useNavigate()

  const load = useCallback(
    () =>
      getActivities()
        .then((response) => {
          setActivities(response.data)
          setError(null)
        })
        .catch((err) => setError(errorMessage(err))),
    [],
  )

  useEffect(() => {
    load()
  }, [load])

  const logButton = (
    <Button variant="contained" startIcon={<AddIcon />} onClick={() => setFormOpen(true)}>
      Log activity
    </Button>
  )

  return (
    <Stack spacing={4}>
      <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 2 }}>
        <Typography variant="h2" component="h1">Activities</Typography>
        {logButton}
      </Box>

      {error && (
        <Alert severity="error" action={<Button color="inherit" onClick={load}>Try again</Button>}>
          {error}
        </Alert>
      )}

      {!activities && !error && (
        <Stack spacing={2} aria-label="Loading activities">
          <Skeleton variant="rounded" height={220} />
          <Skeleton variant="rounded" height={72} />
          <Skeleton variant="rounded" height={72} />
        </Stack>
      )}

      {activities?.length === 0 && (
        <Box sx={{ py: 6, textAlign: 'center' }}>
          <Typography variant="h3" component="h2" gutterBottom>No activities yet</Typography>
          <Typography color="text.secondary">
            Log your first workout to see your week and get AI feedback on it.
          </Typography>
        </Box>
      )}

      {activities?.length > 0 && (
        <>
          <WeekSummary activities={activities} />
          <ActivityList activities={activities} />
        </>
      )}

      {formOpen && (
        <ActivityForm
          onClose={() => setFormOpen(false)}
          onAdded={(activity) => navigate(`/activities/${activity.id}`)}
        />
      )}
    </Stack>
  )
}

export default ActivitiesPage
