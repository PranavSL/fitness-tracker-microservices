import { useState } from 'react'
import { Alert, Box, IconButton, Paper, Stack, Typography } from '@mui/material'
import DeleteIcon from '@mui/icons-material/DeleteOutlined'

import { MEAL_TYPES, grams } from '../food'
import { deleteMeal, errorMessage } from '../services/api'

const MealList = ({ meals, onChanged }) => {
  const [error, setError] = useState(null)
  const sorted = [...meals].sort((a, b) => Object.keys(MEAL_TYPES).indexOf(a.type) - Object.keys(MEAL_TYPES).indexOf(b.type))

  const remove = async (meal) => {
    if (!window.confirm(`Delete this ${MEAL_TYPES[meal.type].toLowerCase()}?`)) return
    try {
      await deleteMeal(meal.id)
      setError(null)
      onChanged()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  return (
    <Stack spacing={2}>
      {error && <Alert severity="error">{error}</Alert>}
      {sorted.map((meal) => (
        <Paper key={meal.id} variant="outlined" component="section" sx={{ p: { xs: 2, sm: 3 } }}>
          <Box sx={{ display: 'flex', alignItems: 'flex-start', gap: 1 }}>
            <Box sx={{ flexGrow: 1 }}>
              <Typography variant="h3" component="h2">{MEAL_TYPES[meal.type]}</Typography>
              <Typography variant="body2" color="text.secondary">
                {grams(meal.totals.protein)} protein, {grams(meal.totals.carbs)} carbs, {grams(meal.totals.fat)} fat
              </Typography>
            </Box>
            <Typography sx={{ fontSize: '1.25rem', fontWeight: 650, whiteSpace: 'nowrap' }}>{meal.totals.kcal} kcal</Typography>
            <IconButton aria-label={`Delete ${MEAL_TYPES[meal.type].toLowerCase()}`} onClick={() => remove(meal)} sx={{ mt: -0.5, mr: -1 }}>
              <DeleteIcon />
            </IconButton>
          </Box>
          <Box component="ul" sx={{ listStyle: 'none', m: 0, mt: 1.5, p: 0 }}>
            {meal.foods.map((food, index) => (
              <Box component="li" key={index} sx={{ display: 'flex', justifyContent: 'space-between', gap: 2, py: 0.5 }}>
                <span>{food.name}, {food.grams} g</span>
                <Typography component="span" color="text.secondary" sx={{ flexShrink: 0 }}>{food.kcal} kcal</Typography>
              </Box>
            ))}
          </Box>
        </Paper>
      ))}
    </Stack>
  )
}

export default MealList
