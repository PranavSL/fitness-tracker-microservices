import axios from 'axios'

const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8768/api'

const api = axios.create({ baseURL: API_URL })

api.interceptors.request.use((config) => {
  const userId = localStorage.getItem('userId')
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = `Bearer ${token}`
    config.headers['X-User-ID'] = userId
  }
  return config
})

export const getActivities = () => api.get('/activities')
export const addActivity = (activity) => api.post('/activities', activity)
export const getRecommendation = (activityId) => api.get(`/recommendations/activity/${activityId}`)

export const errorMessage = (error) => {
  if (error.response?.status === 401) return 'Your session has expired. Sign out and sign in again.'
  if (!error.response) return 'The server can’t be reached. Check that the backend is running, then try again.'
  return 'The server couldn’t complete the request. Try again in a moment.'
}

export const getMeals = (date) => api.get('/meals', { params: { date } })
export const addMeal = (meal) => api.post('/meals', meal)
export const deleteMeal = (id) => api.delete(`/meals/${id}`)

export const estimateMeal = (photo, description) => {
  const form = new FormData()
  if (photo) form.append('photo', photo, 'meal.jpg')
  if (description) form.append('description', description)
  return api.post('/meals/estimate', form)
}

export const getDaily = (date) => api.get('/nutrition/daily', { params: { date } })
export const getDailyTip = (date) => api.get('/nutrition/daily/tip', { params: { date } })
export const saveGoals = (goals) => api.put('/nutrition/goals', goals)
