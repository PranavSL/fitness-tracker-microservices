import { Box, IconButton, Typography } from '@mui/material'
import PreviousIcon from '@mui/icons-material/ChevronLeft'
import NextIcon from '@mui/icons-material/ChevronRight'
import { addDays, dayLabel, today } from '../dates'

const DayPicker = ({ date, onChange }) => (
  <Box sx={{ display: 'flex', alignItems: 'center', gap: 0.5, ml: -1 }}>
    <IconButton aria-label="Previous day" onClick={() => onChange(addDays(date, -1))}><PreviousIcon /></IconButton>
    <Typography aria-live="polite" sx={{ fontWeight: 600, minWidth: 110, textAlign: 'center' }}>{dayLabel(date)}</Typography>
    <IconButton aria-label="Next day" disabled={date >= today()} onClick={() => onChange(addDays(date, 1))}><NextIcon /></IconButton>
  </Box>
)

export default DayPicker
