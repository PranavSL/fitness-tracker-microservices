import { useState } from 'react'
import {
  Alert, Box, Button, Dialog, DialogActions, DialogContent, DialogTitle, MenuItem, TextField,
} from '@mui/material'
import { ACTIVITY_TYPES } from '../activityTypes'
import { addActivity, errorMessage } from '../services/api'

// datetime-local wants local time without a zone, which is also what the backend's LocalDateTime parses.
const localNow = () => {
  const now = new Date()
  return new Date(now - now.getTimezoneOffset() * 60000).toISOString().slice(0, 16)
}

const ActivityForm = ({ onClose, onAdded }) => {
  const [form, setForm] = useState({
    type: 'RUNNING', startTime: localNow(), duration: '', caloriesBurned: '', distanceKm: '', averageHeartRate: '',
  })
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState(null)
  const { hasDistance } = ACTIVITY_TYPES[form.type]

  const field = (name) => ({
    name,
    value: form[name],
    onChange: (e) => setForm({ ...form, [name]: e.target.value }),
    fullWidth: true,
  })
  const number = (min, max, step = 1) => ({ type: 'number', slotProps: { htmlInput: { min, max, step } } })

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    setError(null)

    const additionalMetrics = {}
    if (hasDistance && form.distanceKm) additionalMetrics.distanceKm = Number(form.distanceKm)
    if (form.averageHeartRate) additionalMetrics.averageHeartRate = Number(form.averageHeartRate)

    try {
      const response = await addActivity({
        type: form.type,
        startTime: form.startTime,
        duration: Number(form.duration),
        caloriesBurned: Number(form.caloriesBurned),
        additionalMetrics,
      })
      onAdded(response.data)
    } catch (err) {
      setError(errorMessage(err))
      setSaving(false)
    }
  }

  return (
    <Dialog open onClose={saving ? undefined : onClose} fullWidth maxWidth="sm" aria-labelledby="log-activity-title">
      <form onSubmit={handleSubmit}>
        <DialogTitle id="log-activity-title">Log activity</DialogTitle>
        <DialogContent>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 2, pt: 1 }}>
            <TextField select label="Activity" {...field('type')}>
              {Object.entries(ACTIVITY_TYPES).map(([value, { label }]) => (
                <MenuItem key={value} value={value}>{label}</MenuItem>
              ))}
            </TextField>
            <TextField required label="Started" type="datetime-local" {...field('startTime')} />
            <TextField required label="Duration (min)" {...number(1, 1440)} {...field('duration')} />
            <TextField required label="Calories burned (kcal)" {...number(0, 20000)} {...field('caloriesBurned')} />
            {hasDistance && <TextField label="Distance (km)" {...number(0, 1000, 'any')} {...field('distanceKm')} />}
            <TextField label="Average heart rate (bpm)" {...number(30, 250)} {...field('averageHeartRate')} />
          </Box>
          {error && <Alert severity="error" sx={{ mt: 2 }}>{error}</Alert>}
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 3 }}>
          <Button color="inherit" onClick={onClose} disabled={saving}>Cancel</Button>
          <Button type="submit" variant="contained" loading={saving}>Log activity</Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}

export default ActivityForm
