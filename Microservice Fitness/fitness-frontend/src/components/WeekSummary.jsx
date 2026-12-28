import { Box, Paper, Tooltip, Typography } from '@mui/material'
import { activityDate } from '../activityTypes'

const CHART_HEIGHT = 120

const lastSevenDays = (activities) => {
  const days = Array.from({ length: 7 }, (_, i) => {
    const date = new Date()
    date.setHours(0, 0, 0, 0)
    date.setDate(date.getDate() - (6 - i))
    return { date, minutes: 0, calories: 0, sessions: 0 }
  })
  for (const activity of activities) {
    const day = days.find((d) => d.date.toDateString() === activityDate(activity).toDateString())
    if (!day) continue
    day.minutes += activity.duration ?? 0
    day.calories += activity.caloriesBurned ?? 0
    day.sessions += 1
  }
  return days
}

const Total = ({ label, value }) => (
  <Box>
    <Typography variant="body2" color="text.secondary">{label}</Typography>
    <Typography sx={{ fontSize: '1.5rem', fontWeight: 650, lineHeight: 1.3 }}>
      {value.toLocaleString('en-GB')}
    </Typography>
  </Box>
)

const WeekSummary = ({ activities }) => {
  const days = lastSevenDays(activities)
  const sum = (key) => days.reduce((total, day) => total + day[key], 0)
  const max = Math.max(...days.map((day) => day.minutes), 1)

  return (
    <Paper variant="outlined" component="section" aria-labelledby="week-heading" sx={{ p: { xs: 2, sm: 3 } }}>
      <Typography id="week-heading" variant="h3" component="h2" sx={{ mb: 2 }}>Last 7 days</Typography>
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '140px 1fr' }, gap: { xs: 3, sm: 4 } }}>
        <Box sx={{ display: 'flex', flexDirection: { xs: 'row', sm: 'column' }, justifyContent: 'space-between', gap: 1 }}>
          <Total label="Active minutes" value={sum('minutes')} />
          <Total label="Calories" value={sum('calories')} />
          <Total label="Sessions" value={sum('sessions')} />
        </Box>
        <Box>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>Active minutes per day</Typography>
          <Box role="list" sx={{ display: 'grid', gridTemplateColumns: 'repeat(7, 1fr)' }}>
            {days.map(({ date, minutes, calories, sessions }) => {
              const name = date.toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long' })
              const detail = `${minutes} min, ${calories} kcal, ${sessions} ${sessions === 1 ? 'session' : 'sessions'}`
              return (
                <Tooltip key={date.toISOString()} title={<><strong>{detail}</strong><br />{name}</>}>
                  <Box
                    role="listitem"
                    tabIndex={0}
                    aria-label={`${name}: ${detail}`}
                    sx={{ textAlign: 'center', borderRadius: 1, '&:hover .bar': { opacity: 0.8 } }}
                  >
                    <Box sx={{ height: CHART_HEIGHT + 24, display: 'flex', flexDirection: 'column', justifyContent: 'flex-end', alignItems: 'center', borderBottom: 1, borderColor: 'divider' }}>
                      {minutes > 0 && (
                        <>
                          <Typography variant="body2">{minutes}</Typography>
                          <Box
                            className="bar"
                            sx={{ width: 24, height: Math.max((minutes / max) * CHART_HEIGHT, 4), bgcolor: 'primary.main', borderRadius: '4px 4px 0 0' }}
                          />
                        </>
                      )}
                    </Box>
                    <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                      {date.toLocaleDateString('en-GB', { weekday: 'short' })}
                    </Typography>
                  </Box>
                </Tooltip>
              )
            })}
          </Box>
        </Box>
      </Box>
    </Paper>
  )
}

export default WeekSummary
