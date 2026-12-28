import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { Alert, Box, Button, LinearProgress, Paper, Skeleton, Stack, Typography } from '@mui/material'
import AddIcon from '@mui/icons-material/Add'

import { activityType } from '../activityTypes'
import { today } from '../dates'
import { MEAL_TYPES, grams } from '../food'
import { errorMessage, getDaily, getDailyTip, getMeals } from '../services/api'
import ActivityForm from './ActivityForm'
import DayPicker from './DayPicker'
import GoalsForm from './GoalsForm'
import MealForm from './MealForm'

const number = (value) => value.toLocaleString('en-GB')

const Meter = ({ label, value, max, text }) => (
  <Box>
    <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 2, mb: 0.75 }}>
      <Typography sx={{ fontWeight: 600 }}>{label}</Typography>
      <Typography color="text.secondary">{text}</Typography>
    </Box>
    <LinearProgress
      variant="determinate"
      value={Math.min(100, max > 0 ? (value / max) * 100 : 0)}
      aria-label={`${label}: ${text}`}
      sx={{ height: 8, borderRadius: 4 }}
    />
  </Box>
)

const Entry = ({ to, state, title, detail, kcal }) => (
  <Box component="li" sx={{ borderTop: 1, borderColor: 'divider', '&:first-of-type': { borderTop: 0 } }}>
    <Box component={Link} to={to} state={state} sx={{ display: 'flex', justifyContent: 'space-between', gap: 2, py: 1.25, color: 'text.primary', textDecoration: 'none', '&:hover .title': { textDecoration: 'underline' } }}>
      <Box sx={{ minWidth: 0 }}>
        <Typography className="title" sx={{ fontWeight: 600 }}>{title}</Typography>
        <Typography variant="body2" color="text.secondary" noWrap>{detail}</Typography>
      </Box>
      <Typography sx={{ flexShrink: 0 }}>{number(kcal)} kcal</Typography>
    </Box>
  </Box>
)

const Entries = ({ title, empty, action, children }) => (
  <Paper variant="outlined" component="section" sx={{ p: { xs: 2, sm: 3 } }}>
    <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', mb: 1 }}>
      <Typography variant="h3" component="h2">{title}</Typography>
      {action}
    </Box>
    {children.length > 0
      ? <Box component="ul" sx={{ listStyle: 'none', m: 0, p: 0 }}>{children}</Box>
      : <Typography color="text.secondary">{empty}</Typography>}
  </Paper>
)

const TodayPage = () => {
  const [date, setDate] = useState(today())
  const [loaded, setLoaded] = useState(null)
  const [tip, setTip] = useState(null)
  const [error, setError] = useState(null)
  const [version, setVersion] = useState(0)
  const [dialog, setDialog] = useState(null)
  const navigate = useNavigate()

  useEffect(() => {
    let current = true
    Promise.all([getDaily(date), getMeals(date)])
      .then(([daily, meals]) => {
        if (!current) return
        setLoaded({ date, day: daily.data, meals: meals.data })
        setError(null)
        // A tip is a bonus: load it after the numbers, and do without it if that fails.
        if (date === today()) {
          getDailyTip(date)
            .then((response) => current && setTip({ date, text: response.data.tip }))
            .catch(() => current && setTip(null))
        }
      })
      .catch((err) => current && setError(errorMessage(err)))
    return () => {
      current = false
    }
  }, [date, version])

  const reload = () => {
    setDialog(null)
    setVersion((v) => v + 1)
  }

  const { day, meals } = loaded?.date === date ? loaded : {}
  const tipText = tip?.date === date ? tip.text : null
  const budget = day ? day.goals.kcal + day.burned : 0

  return (
    <Stack spacing={3}>
      <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 2 }}>
        <Typography variant="h2" component="h1">Your day</Typography>
        <DayPicker date={date} onChange={setDate} />
      </Box>

      {error && (
        <Alert severity="error" action={<Button color="inherit" onClick={reload}>Try again</Button>}>{error}</Alert>
      )}
      {!day && !error && <Skeleton variant="rounded" height={260} />}

      {day && (
        <>
          <Paper variant="outlined" component="section" aria-label="Summary" sx={{ p: { xs: 2, sm: 3 } }}>
            <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 2, mb: 3 }}>
              <Box>
                <Typography variant="h1" component="p">{number(Math.abs(day.remainingKcal))} kcal</Typography>
                <Typography color="text.secondary">
                  {day.remainingKcal >= 0 ? 'left' : 'over'}: {number(day.goals.kcal)} goal + {number(day.burned)} burned − {number(day.eaten.kcal)} eaten
                </Typography>
              </Box>
              <Button onClick={() => setDialog('goals')} sx={{ flexShrink: 0 }}>{day.goals.isDefault ? 'Set goals' : 'Edit goals'}</Button>
            </Box>
            <Stack spacing={2.5}>
              <Meter label="Calories" value={day.eaten.kcal} max={budget} text={`${number(day.eaten.kcal)} of ${number(budget)} kcal`} />
              <Meter label="Protein" value={day.eaten.protein} max={day.goals.protein} text={`${Math.round(day.eaten.protein)} of ${day.goals.protein} g`} />
              <Typography color="text.secondary">Carbs {grams(day.eaten.carbs)}, fat {grams(day.eaten.fat)}</Typography>
            </Stack>
            {tipText && (
              <Box sx={{ mt: 3, pt: 2.5, borderTop: 1, borderColor: 'divider' }}>
                <Typography variant="h3" component="h2" sx={{ mb: 0.5 }}>Tip for today</Typography>
                <Typography sx={{ maxWidth: '65ch' }}>{tipText}</Typography>
              </Box>
            )}
          </Paper>

          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: 'minmax(0, 1fr)', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 3, alignItems: 'start' }}>
            <Entries title="Meals" empty="Nothing logged yet." action={<Button startIcon={<AddIcon />} onClick={() => setDialog('meal')}>Add meal</Button>}>
              {meals.map((meal) => (
                <Entry key={meal.id} to="/food" state={{ date }} title={MEAL_TYPES[meal.type]} detail={meal.foods.map((food) => food.name).join(', ')} kcal={meal.totals.kcal} />
              ))}
            </Entries>
            <Entries title="Workouts" empty="Nothing logged yet." action={<Button startIcon={<AddIcon />} onClick={() => setDialog('activity')}>Log activity</Button>}>
              {day.workouts.map((workout) => (
                <Entry key={workout.activityId} to={`/activities/${workout.activityId}`} title={activityType(workout.type).label} detail={`${workout.duration ?? '–'} min`} kcal={workout.kcal} />
              ))}
            </Entries>
          </Box>
        </>
      )}

      {dialog === 'meal' && <MealForm date={date} onClose={() => setDialog(null)} onAdded={reload} />}
      {dialog === 'activity' && <ActivityForm onClose={() => setDialog(null)} onAdded={(activity) => navigate(`/activities/${activity.id}`)} />}
      {dialog === 'goals' && <GoalsForm goals={day.goals} onClose={() => setDialog(null)} onSaved={reload} />}
    </Stack>
  )
}

export default TodayPage
