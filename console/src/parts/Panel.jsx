import { Alert, Box, CircularProgress, Paper, Typography } from '@mui/material'
import { errorText } from '../format'

export function Panel({ title, children, sx }) {
  return (
    <Paper sx={{ p: { xs: 2, sm: 3 }, minWidth: 0, ...sx }}>
      {title && <Typography variant="h2" sx={{ mb: 2 }}>{title}</Typography>}
      {children}
    </Paper>
  )
}

export function PageTitle({ title, text, children }) {
  return (
    <Box sx={{ display: 'flex', alignItems: 'flex-end', gap: 2, flexWrap: 'wrap', mb: 3 }}>
      <Box sx={{ flexGrow: 1 }}>
        <Typography variant="h1">{title}</Typography>
        <Typography color="textSecondary" sx={{ mt: 0.5, maxWidth: 640 }}>{text}</Typography>
      </Box>
      {children}
    </Box>
  )
}

// Every page waits and fails in the same way
export function WaitFor({ query, children }) {
  if (query.isPending) return <CircularProgress aria-label="Loading" />
  if (query.isError) return <Alert severity="error">{errorText(query.error)}</Alert>
  return children(query.data)
}
