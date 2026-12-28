import { useEffect, useState } from 'react'
import { useLocation } from 'react-router'
import { Alert, Box, Button, Paper, Skeleton, Stack, Typography } from '@mui/material'
import AddIcon from '@mui/icons-material/Add'

import { today } from '../dates'
import { errorMessage, getMeals } from '../services/api'
import DayPicker from './DayPicker'
import MealForm from './MealForm'
import MealList from './MealList'

const FoodPage = () => {
  const location = useLocation()
  const [date, setDate] = useState(location.state?.date ?? today())
  const [loaded, setLoaded] = useState(null)
  const [error, setError] = useState(null)
  const [formOpen, setFormOpen] = useState(false)
  const [version, setVersion] = useState(0)

  useEffect(() => {
    let current = true
    getMeals(date)
      .then((response) => {
        if (!current) return
        setLoaded({ date, meals: response.data })
        setError(null)
      })
      .catch((err) => current && setError(errorMessage(err)))
    return () => {
      current = false
    }
  }, [date, version])

  const reload = () => setVersion((v) => v + 1)
  const meals = loaded?.date === date ? loaded.meals : null

  return (
    <Stack spacing={3}>
      <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 2 }}>
        <Typography variant="h2" component="h1">Food</Typography>
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => setFormOpen(true)}>Add meal</Button>
      </Box>
      <DayPicker date={date} onChange={setDate} />

      {error && (
        <Alert severity="error" action={<Button color="inherit" onClick={reload}>Try again</Button>}>{error}</Alert>
      )}
      {!meals && !error && <Skeleton variant="rounded" height={160} />}
      {meals?.length === 0 && (
        <Paper variant="outlined" sx={{ p: 4, textAlign: 'center' }}>
          <Typography variant="h3" component="h2" gutterBottom>No meals on this day</Typography>
          <Typography color="text.secondary">Take a photo of your plate or describe what you ate.</Typography>
        </Paper>
      )}
      {meals?.length > 0 && <MealList meals={meals} onChanged={reload} />}

      {formOpen && (
        <MealForm
          date={date}
          onClose={() => setFormOpen(false)}
          onAdded={() => {
            setFormOpen(false)
            reload()
          }}
        />
      )}
    </Stack>
  )
}

export default FoodPage
