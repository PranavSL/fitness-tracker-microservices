import { useEffect, useRef, useState } from 'react'
import {
  Alert, Box, Button, Dialog, DialogActions, DialogContent, DialogTitle, IconButton, MenuItem, Stack, TextField, Typography,
} from '@mui/material'
import CameraIcon from '@mui/icons-material/PhotoCameraOutlined'
import RemoveIcon from '@mui/icons-material/Close'

import { dayLabel } from '../dates'
import { MEAL_TYPES, mealTypeForNow, shrinkPhoto } from '../food'
import { addMeal, errorMessage, estimateMeal } from '../services/api'

const NUMBERS = ['kcal', 'protein', 'carbs', 'fat']
const LABELS = { kcal: 'kcal', protein: 'Protein (g)', carbs: 'Carbs (g)', fat: 'Fat (g)' }

const emptyRow = { name: '', grams: '', kcal: '', protein: '', carbs: '', fat: '' }

const toRow = (food) => ({ ...food, estimate: food })

const round = (value, key) => (key === 'kcal' ? Math.round(value) : Math.round(value * 10) / 10)

// Correcting the portion of an estimated food scales everything else with it.
const withGrams = (row, grams) => {
  const next = { ...row, grams }
  if (!row.estimate || !(Number(grams) > 0)) return next
  const factor = Number(grams) / row.estimate.grams
  for (const key of NUMBERS) next[key] = round(row.estimate[key] * factor, key)
  next.kcalMin = Math.round(row.estimate.kcalMin * factor)
  next.kcalMax = Math.round(row.estimate.kcalMax * factor)
  return next
}

const toFood = (row) => ({
  name: row.name.trim(),
  grams: Number(row.grams),
  kcal: Number(row.kcal),
  kcalMin: row.kcalMin,
  kcalMax: row.kcalMax,
  protein: Number(row.protein || 0),
  carbs: Number(row.carbs || 0),
  fat: Number(row.fat || 0),
})

const estimateError = (err) => {
  const status = err.response?.status
  if (status === 502 || status === 503) return 'The estimate didn’t work this time. Try again, or enter the foods yourself.'
  if (status === 400 || status === 413 || status === 415) return `${err.response.data?.detail ?? 'This photo can’t be used'}.`
  return errorMessage(err)
}

const MealForm = ({ date, onClose, onAdded }) => {
  const [type, setType] = useState(mealTypeForNow())
  const [photo, setPhoto] = useState(null)
  const [description, setDescription] = useState('')
  const [rows, setRows] = useState(null)
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState(null)
  const fileInput = useRef(null)

  useEffect(() => () => photo && URL.revokeObjectURL(photo.url), [photo])

  const choosePhoto = async (event) => {
    const file = event.target.files[0]
    event.target.value = ''
    if (!file) return
    try {
      const blob = await shrinkPhoto(file)
      setPhoto({ blob, url: URL.createObjectURL(blob) })
      setMessage(null)
    } catch {
      setMessage({ severity: 'error', text: 'This photo can’t be opened. Use a JPEG, PNG or WebP photo.' })
    }
  }

  const estimate = async () => {
    setBusy(true)
    setMessage(null)
    try {
      const { data } = await estimateMeal(photo?.blob, description.trim())
      if (data.foods.length > 0) setRows(data.foods.map(toRow))
      else setMessage({ severity: 'info', text: 'No food was recognised. Try another photo, or describe the meal.' })
    } catch (err) {
      setMessage({ severity: 'error', text: estimateError(err) })
    } finally {
      setBusy(false)
    }
  }

  const save = async (event) => {
    event.preventDefault()
    setBusy(true)
    setMessage(null)
    try {
      await addMeal({ date, type, foods: rows.map(toFood) })
      onAdded()
    } catch (err) {
      setMessage({ severity: 'error', text: errorMessage(err) })
      setBusy(false)
    }
  }

  const updateRow = (index, change) => setRows(rows.map((row, i) => (i === index ? change(row) : row)))
  const sum = (key) => rows.reduce((total, row) => total + Number(row[key] ?? row.kcal ?? 0), 0)
  const estimated = rows?.some((row) => row.kcalMin != null)

  const numberField = (row, index, key, label, onChange) => (
    <TextField
      key={key}
      size="small"
      label={label}
      type="number"
      required={key === 'grams' || key === 'kcal'}
      value={row[key]}
      onChange={(e) => onChange(e.target.value)}
      slotProps={{ htmlInput: { min: key === 'grams' ? 1 : 0, max: key === 'kcal' ? 10000 : 5000, step: key === 'grams' || key === 'kcal' ? 1 : 'any', 'aria-label': `${label}, food ${index + 1}` } }}
    />
  )

  return (
    <Dialog open onClose={busy ? undefined : onClose} fullWidth maxWidth="sm" aria-labelledby="meal-title">
      <form onSubmit={save}>
        <DialogTitle id="meal-title">Add meal, {dayLabel(date).toLowerCase()}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            <TextField select label="Meal" value={type} onChange={(e) => setType(e.target.value)}>
              {Object.entries(MEAL_TYPES).map(([value, label]) => <MenuItem key={value} value={value}>{label}</MenuItem>)}
            </TextField>

            {photo && (
              <Box component="img" src={photo.url} alt="Your meal" sx={{ width: '100%', maxHeight: 220, objectFit: 'cover', borderRadius: 1 }} />
            )}

            {!rows && (
              <>
                <input ref={fileInput} type="file" accept="image/*" hidden onChange={choosePhoto} />
                <Button variant="outlined" startIcon={<CameraIcon />} onClick={() => fileInput.current.click()} disabled={busy}>
                  {photo ? 'Change photo' : 'Add photo'}
                </Button>
                <TextField
                  label="Description"
                  placeholder="For example: 2 eggs, 100 g rice"
                  helperText="Optional with a photo. Amounts make the estimate better."
                  multiline
                  minRows={2}
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  slotProps={{ htmlInput: { maxLength: 500 } }}
                />
                <Typography variant="body2" color="text.secondary">
                  Photo and description are sent to Google Gemini for the estimate. This app doesn’t store the photo.
                </Typography>
              </>
            )}

            {rows?.map((row, index) => (
              <Box key={index} role="group" aria-label={`Food ${index + 1}`} sx={{ borderTop: 1, borderColor: 'divider', pt: 2 }}>
                <Box sx={{ display: 'flex', gap: 1, mb: 1.5 }}>
                  <TextField
                    size="small"
                    label="Food"
                    required
                    fullWidth
                    value={row.name}
                    onChange={(e) => updateRow(index, (r) => ({ ...r, name: e.target.value }))}
                    slotProps={{ htmlInput: { maxLength: 100 } }}
                  />
                  <IconButton aria-label={`Remove food ${index + 1}`} onClick={() => setRows(rows.filter((_, i) => i !== index))}>
                    <RemoveIcon />
                  </IconButton>
                </Box>
                <Box sx={{ display: 'grid', gridTemplateColumns: { xs: 'repeat(2, 1fr)', sm: 'repeat(5, 1fr)' }, gap: 1 }}>
                  {numberField(row, index, 'grams', 'Grams', (value) => updateRow(index, (r) => withGrams(r, value)))}
                  {NUMBERS.map((key) =>
                    numberField(row, index, key, LABELS[key], (value) =>
                      // Once someone types their own numbers, the AI range no longer applies.
                      updateRow(index, (r) => ({ ...r, [key]: value, estimate: undefined, kcalMin: undefined, kcalMax: undefined }))))}
                </Box>
              </Box>
            ))}

            {rows && (
              <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 2 }}>
                <Button onClick={() => setRows([...rows, emptyRow])} disabled={rows.length >= 30}>Add food</Button>
                <Box sx={{ textAlign: 'right' }}>
                  <Typography sx={{ fontWeight: 650 }}>{sum('kcal')} kcal</Typography>
                  {estimated && (
                    <Typography variant="body2" color="text.secondary">
                      Likely between {sum('kcalMin')} and {sum('kcalMax')}
                    </Typography>
                  )}
                </Box>
              </Box>
            )}
            {estimated && (
              <Alert severity="info">This is an estimate. Check the portions: changing the grams adjusts the rest.</Alert>
            )}
            {message && <Alert severity={message.severity}>{message.text}</Alert>}
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 3 }}>
          <Button color="inherit" onClick={onClose} disabled={busy}>Cancel</Button>
          {rows ? (
            <Button key="save" type="submit" variant="contained" loading={busy} disabled={rows.length === 0}>Save meal</Button>
          ) : (
            <>
              <Button key="manual" onClick={() => setRows([emptyRow])} disabled={busy}>Enter yourself</Button>
              <Button key="estimate" variant="contained" onClick={estimate} loading={busy} disabled={!photo && !description.trim()}>Estimate</Button>
            </>
          )}
        </DialogActions>
      </form>
    </Dialog>
  )
}

export default MealForm
