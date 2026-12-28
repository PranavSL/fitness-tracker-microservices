import { Link } from 'react-router'
import { Box, Divider, List, ListItem, ListItemButton, ListItemIcon, Paper, Typography } from '@mui/material'
import { activityDate, activityType, formatDate } from '../activityTypes'

const ActivityList = ({ activities }) => {
  const sorted = [...activities].sort((a, b) => activityDate(b) - activityDate(a))

  return (
    <Box component="section" aria-labelledby="history-heading">
      <Typography id="history-heading" variant="h3" component="h2" sx={{ mb: 1.5 }}>History</Typography>
      <Paper variant="outlined" sx={{ overflow: 'hidden' }}>
        <List disablePadding>
          {sorted.map((activity, index) => {
            const { label, Icon } = activityType(activity.type)
            return (
              <Box component="li" key={activity.id} sx={{ listStyle: 'none' }}>
                {index > 0 && <Divider />}
                <ListItem component="div" disablePadding>
                  <ListItemButton component={Link} to={`/activities/${activity.id}`} sx={{ py: 1.5, px: { xs: 2, sm: 3 } }}>
                    <ListItemIcon sx={{ minWidth: 44, color: 'primary.main' }}><Icon /></ListItemIcon>
                    <Box sx={{ flexGrow: 1, minWidth: 0 }}>
                      <Typography sx={{ fontWeight: 600 }}>{label}</Typography>
                      <Typography variant="body2" color="text.secondary">{formatDate(activityDate(activity))}</Typography>
                    </Box>
                    <Box sx={{ textAlign: 'right', fontVariantNumeric: 'tabular-nums' }}>
                      <Typography sx={{ fontWeight: 600 }}>{activity.duration ?? '–'} min</Typography>
                      <Typography variant="body2" color="text.secondary">{activity.caloriesBurned ?? '–'} kcal</Typography>
                    </Box>
                  </ListItemButton>
                </ListItem>
              </Box>
            )
          })}
        </List>
      </Paper>
    </Box>
  )
}

export default ActivityList
