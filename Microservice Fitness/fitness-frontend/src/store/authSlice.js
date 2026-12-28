import { createSlice } from '@reduxjs/toolkit'

// Starts empty on purpose: AuthProvider owns the session, and a token left over
// in localStorage may already be expired.
const initialState = { user: null, token: null, userId: null }

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    setCredentials: (state, action) => {
      const { user, token } = action.payload
      state.user = user
      state.token = token
      state.userId = user.sub

      localStorage.setItem('token', token)
      localStorage.setItem('user', JSON.stringify(user))
      localStorage.setItem('userId', user.sub)
    },
    logout: () => {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      localStorage.removeItem('userId')
      return initialState
    },
  },
})

export const { setCredentials, logout } = authSlice.actions
export default authSlice.reducer
