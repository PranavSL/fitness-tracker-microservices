import { useEffect, useState } from 'react'
import { Alert, Box, Button, LinearProgress, Paper, Typography } from '@mui/material'
import { errorMessage, getRecommendation } from '../services/api'

const POLL_INTERVAL_MS = 3000
const MAX_ATTEMPTS = 20

// The AI service joins its analysis as "Overall:...\n\nPace:...", so split it back into sections.
const parseAnalysis = (text = '') =>
  text.split('\n\n').filter(Boolean).map((part) => {
    const match = part.match(/^(Overall|Pace|Heart Rate|Calories)\s*:\s*([\s\S]*)$/)
    return match ? { title: match[1], body: match[2] } : { title: null, body: part }
  })

// Improvements and suggestions arrive as "Title: detail".
const splitTitle = (text) => {
  const index = text.indexOf(': ')
  return index > 0 && index < 80 ? [text.slice(0, index), text.slice(index + 2)] : [null, text]
}

const Section = ({ title, items }) =>
  items?.length > 0 && (
    <Box component="section" sx={{ mt: 4 }}>
      <Typography variant="h3" sx={{ mb: 1 }}>{title}</Typography>
      <Box component="ul" sx={{ m: 0, pl: 2.5, '& li': { mb: 1 } }}>
        {items.map((item) => {
          const [name, detail] = splitTitle(item)
          return (
            <li key={item}>
              {name && <strong>{name}. </strong>}
              {detail}
            </li>
          )
        })}
      </Box>
    </Box>
  )

const Recommendation = ({ activityId }) => {
  const [recommendation, setRecommendation] = useState(null)
  const [timedOut, setTimedOut] = useState(false)
  const [error, setError] = useState(null)
  const [round, setRound] = useState(0)

  // Feedback is generated asynchronously through Kafka, so poll until it is there.
  useEffect(() => {
    let cancelled = false
    let timer
    const poll = async (attempt) => {
      try {
        const response = await getRecommendation(activityId)
        if (!cancelled) setRecommendation(response.data)
      } catch (err) {
        if (cancelled) return
        // 404 means the feedback isn't ready yet.
        if (err.response?.status !== 404) setError(errorMessage(err))
        else if (attempt >= MAX_ATTEMPTS) setTimedOut(true)
        else timer = setTimeout(() => poll(attempt + 1), POLL_INTERVAL_MS)
      }
    }
    poll(1)
    return () => {
      cancelled = true
      clearTimeout(timer)
    }
  }, [activityId, round])

  const retry = () => {
    setTimedOut(false)
    setError(null)
    setRound(round + 1)
  }

  return (
    <Paper variant="outlined" aria-live="polite" sx={{ p: { xs: 2, sm: 3 }, '& p, & li': { maxWidth: '68ch' } }}>
      <Typography variant="h2" gutterBottom>AI feedback</Typography>

      {timedOut && (
        <Alert severity="warning" action={<Button color="inherit" onClick={retry}>Check again</Button>}>
          There’s no feedback for this activity yet. The AI service may be busy or offline.
        </Alert>
      )}

      {error && (
        <Alert severity="error" action={<Button color="inherit" onClick={retry}>Try again</Button>}>{error}</Alert>
      )}

      {!recommendation && !timedOut && !error && (
        <>
          <Typography color="text.secondary" sx={{ mb: 2 }}>
            Analysing your workout. This usually takes a few seconds.
          </Typography>
          <LinearProgress aria-label="Analysing workout" />
        </>
      )}

      {recommendation && (
        <>
          {parseAnalysis(recommendation.recommendation).map(({ title, body }) => (
            <Typography key={body} sx={{ mb: 1.5 }}>
              {title && title !== 'Overall' && <strong>{title}. </strong>}
              {body}
            </Typography>
          ))}
          <Section title="What to improve" items={recommendation.improvements} />
          <Section title="Next workouts" items={recommendation.suggestions} />
          <Section title="Safety" items={recommendation.safety} />
        </>
      )}
    </Paper>
  )
}

export default Recommendation
