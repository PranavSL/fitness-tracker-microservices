import { useState } from 'react'
import { Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle, Stack, TextField, Typography } from '@mui/material'
import { errorMessage, saveGoals } from '../services/api'

const GoalsForm = ({ goals, onClose, onSaved }) => {
  const [kcal, setKcal] = useState(goals.kcal)
  const [protein, setProtein] = useState(goals.protein)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState(null)

  const save = async (event) => {
    event.preventDefault()
    setSaving(true)
    setError(null)
    try {
      await saveGoals({ kcal: Number(kcal), protein: Number(protein) })
      onSaved()
    } catch (err) {
      setError(errorMessage(err))
      setSaving(false)
    }
  }

  return (
    <Dialog open onClose={saving ? undefined : onClose} fullWidth maxWidth="xs" aria-labelledby="goals-title">
      <form onSubmit={save}>
        <DialogTitle id="goals-title">Daily goals</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            <TextField required label="Calories (kcal)" name="kcal" type="number" value={kcal} onChange={(e) => setKcal(e.target.value)} slotProps={{ htmlInput: { min: 1200, max: 6000 } }} />
            <TextField required label="Protein (g)" name="protein" type="number" value={protein} onChange={(e) => setProtein(e.target.value)} slotProps={{ htmlInput: { min: 20, max: 400 } }} />
            <Typography variant="body2" color="text.secondary">
              Set the calories for a day without training. Workouts are added on top.
            </Typography>
            {error && <Alert severity="error">{error}</Alert>}
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 3 }}>
          <Button color="inherit" onClick={onClose} disabled={saving}>Cancel</Button>
          <Button type="submit" variant="contained" loading={saving}>Save goals</Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}

export default GoalsForm
