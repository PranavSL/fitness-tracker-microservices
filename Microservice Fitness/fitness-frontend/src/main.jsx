import ReactDOM from 'react-dom/client'
import { Provider } from 'react-redux'
import { AuthProvider } from 'react-oauth2-code-pkce'
import CssBaseline from '@mui/material/CssBaseline'
import { ThemeProvider } from '@mui/material/styles'
import '@fontsource-variable/figtree'

import './index.css'
import App from './App'
import { authConfig } from './authConfig'
import { store } from './store/store'
import { theme } from './theme'

ReactDOM.createRoot(document.getElementById('root')).render(
  <AuthProvider authConfig={authConfig}>
    <Provider store={store}>
      <ThemeProvider theme={theme}>
        <CssBaseline />
        <App />
      </ThemeProvider>
    </Provider>
  </AuthProvider>,
)
