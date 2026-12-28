import RunIcon from '@mui/icons-material/DirectionsRun'
import WalkIcon from '@mui/icons-material/DirectionsWalk'
import BikeIcon from '@mui/icons-material/DirectionsBike'
import SwimIcon from '@mui/icons-material/Pool'
import WeightsIcon from '@mui/icons-material/FitnessCenter'
import YogaIcon from '@mui/icons-material/SelfImprovement'
import HiitIcon from '@mui/icons-material/Bolt'
import CardioIcon from '@mui/icons-material/MonitorHeart'
import StretchIcon from '@mui/icons-material/SportsGymnastics'
import OtherIcon from '@mui/icons-material/MoreHoriz'

// Keys match the ActivityType enum in activityservice.
export const ACTIVITY_TYPES = {
  RUNNING: { label: 'Running', Icon: RunIcon, hasDistance: true },
  WALKING: { label: 'Walking', Icon: WalkIcon, hasDistance: true },
  CYCLING: { label: 'Cycling', Icon: BikeIcon, hasDistance: true },
  SWIMMING: { label: 'Swimming', Icon: SwimIcon, hasDistance: true },
  WEIGHT_TRAINING: { label: 'Weight training', Icon: WeightsIcon },
  YOGA: { label: 'Yoga', Icon: YogaIcon },
  HIIT: { label: 'HIIT', Icon: HiitIcon },
  CARDIO: { label: 'Cardio', Icon: CardioIcon },
  STRETCHING: { label: 'Stretching', Icon: StretchIcon },
  OTHER: { label: 'Other', Icon: OtherIcon },
}

export const activityType = (type) => ACTIVITY_TYPES[type] ?? ACTIVITY_TYPES.OTHER

export const activityDate = (activity) => new Date(activity.startTime ?? activity.createdAt)

export const formatDate = (date) =>
  date.toLocaleString('en-GB', { weekday: 'short', day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })
