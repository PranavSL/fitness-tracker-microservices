import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { Alert, Box, Button, Paper, Skeleton, Stack, Typography } from '@mui/material'
import BackIcon from '@mui/icons-material/ArrowBack'

import { activityDate, activityType, formatDate } from '../activityTypes'
import { errorMessage, getActivities } from '../services/api'
import Recommendation from './Recommendation'

const Metric = ({ label, value }) => (
  <Box>
    <Typography variant="body2" color="text.secondary">{label}</Typography>
    <Typography sx={{ fontSize: '1.25rem', fontWeight: 650 }}>{value}</Typography>
  </Box>
)

const ActivityDetail = () => {
  const { id } = useParams()
  const [activity, setActivity] = useState(null)
  const [error, setError] = useState(null)

  // The activity service has no GET /activities/{id} yet, so look it up in the list.
  useEffect(() => {
    getActivities()
      .then((response) => {
        const found = response.data.find((item) => item.id === id)
        if (found) setActivity(found)
        else setError('This activity doesn’t exist or belongs to another account.')
      })
      .catch((err) => setError(errorMessage(err)))
  }, [id])

  const { label, Icon } = activityType(activity?.type)
  const metrics = activity?.additionalMetrics ?? {}

  return (
    <Stack spacing={3}>
      <Button component={Link} to="/activities" color="inherit" startIcon={<BackIcon />} sx={{ alignSelf: 'flex-start', ml: -1 }}>
        Activities
      </Button>

      {error && <Alert severity="error">{error}</Alert>}
      {!activity && !error && <Skeleton variant="rounded" height={160} />}

      {activity && (
        <>
          <Paper variant="outlined" sx={{ p: { xs: 2, sm: 3 } }}>
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, mb: 3 }}>
              <Icon sx={{ fontSize: 36, color: 'primary.main' }} />
              <Box>
                <Typography variant="h2" component="h1">{label}</Typography>
                <Typography color="text.secondary">{formatDate(activityDate(activity))}</Typography>
              </Box>
            </Box>
            <Box sx={{ display: 'flex', flexWrap: 'wrap', columnGap: 5, rowGap: 2 }}>
              <Metric label="Duration" value={`${activity.duration ?? '–'} min`} />
              <Metric label="Calories" value={`${activity.caloriesBurned ?? '–'} kcal`} />
              {metrics.distanceKm && <Metric label="Distance" value={`${metrics.distanceKm} km`} />}
              {metrics.averageHeartRate && <Metric label="Avg heart rate" value={`${metrics.averageHeartRate} bpm`} />}
            </Box>
          </Paper>
          <Recommendation key={id} activityId={id} />
        </>
      )}
    </Stack>
  )
}

export default ActivityDetail
