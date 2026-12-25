import { createTheme } from '@mui/material/styles'
import '@fontsource-variable/bricolage-grotesque'
import '@fontsource-variable/instrument-sans'

const headingFont = '"Bricolage Grotesque Variable", system-ui, sans-serif'

// main = the main AI, backup = the backup AI. The same two colors on every page
const light = {
  primary: { main: '#9b2c5e' },
  error: { main: '#c9372c' },
  background: { default: '#f1f4f6', paper: '#ffffff' },
  text: { primary: '#2a1a2e', secondary: '#6b5f70' },
  divider: '#dcdfe5',
  route: { main: '#008f88', backup: '#c77a00', track: '#c9ced6' },
}
const dark = {
  primary: { main: '#f08bb4' },
  error: { main: '#e8604f' },
  background: { default: '#1c131f', paper: '#271b2b' },
  text: { primary: '#f2eaf4', secondary: '#b9a9be' },
  divider: '#3d2e42',
  route: { main: '#1fa79c', backup: '#c98a1c', track: '#54425a' },
}

export const menuColors = { background: '#3a1d3f', text: '#f4eaf6', quiet: '#c9b3cd', chosen: '#5b3462' }

export const theme = createTheme({
  cssVariables: { colorSchemeSelector: 'class' },
  colorSchemes: { light: { palette: light }, dark: { palette: dark } },
  shape: { borderRadius: 6 },
  typography: {
    fontFamily: '"Instrument Sans Variable", system-ui, sans-serif',
    h1: { fontFamily: headingFont, fontSize: '2rem', fontWeight: 700, letterSpacing: '-0.02em' },
    h2: { fontFamily: headingFont, fontSize: '1.2rem', fontWeight: 650 },
    button: { textTransform: 'none', fontWeight: 600 },
  },
  components: {
    MuiButton: { defaultProps: { disableElevation: true } },
    MuiPaper: { defaultProps: { elevation: 0 }, styleOverrides: { root: { backgroundImage: 'none' } } },
    MuiTableCell: {
      styleOverrides: {
        root: ({ theme }) => ({ fontVariantNumeric: 'tabular-nums', borderColor: theme.vars.palette.divider }),
        head: ({ theme }) => ({ color: theme.vars.palette.text.secondary, fontWeight: 600 }),
      },
    },
  },
})
