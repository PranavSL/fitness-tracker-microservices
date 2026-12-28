import { createTheme } from '@mui/material/styles'

const font = '"Figtree Variable", system-ui, sans-serif'

export const theme = createTheme({
  cssVariables: true,
  colorSchemes: {
    light: {
      palette: {
        primary: { main: '#0B7A55', contrastText: '#ffffff' },
        background: { default: '#F2F5F4', paper: '#ffffff' },
        text: { primary: '#14201B', secondary: '#55635D' },
        divider: '#DCE3E0',
      },
    },
    dark: {
      palette: {
        primary: { main: '#2FA67A', contrastText: '#06130E' },
        background: { default: '#111715', paper: '#1A211E' },
        text: { primary: '#E8EEEB', secondary: '#A3B0AA' },
        divider: '#2D3733',
      },
    },
  },
  shape: { borderRadius: 10 },
  typography: {
    fontFamily: font,
    h1: { fontSize: '2.75rem', fontWeight: 700, lineHeight: 1.1, letterSpacing: '-0.02em' },
    h2: { fontSize: '1.75rem', fontWeight: 700, lineHeight: 1.2, letterSpacing: '-0.01em' },
    h3: { fontSize: '1.125rem', fontWeight: 650, lineHeight: 1.35 },
    button: { textTransform: 'none', fontWeight: 600 },
  },
  components: {
    MuiButton: { defaultProps: { disableElevation: true } },
    MuiPaper: {
      styleOverrides: {
        outlined: ({ theme }) => ({ borderColor: theme.vars.palette.divider }),
      },
    },
  },
})
