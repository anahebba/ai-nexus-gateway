import { Alert, Box, CircularProgress } from '@mui/material'
import { useQuery } from '@tanstack/react-query'
import { whoAmI } from './api/consoleApi'
import HomePage from './HomePage'
import LoginPage from './LoginPage'

export default function App() {
  const { data: person, isPending, isError } = useQuery({ queryKey: ['me'], queryFn: whoAmI })

  if (isPending) return <Box sx={{ display: 'grid', placeItems: 'center', minHeight: '100vh' }}><CircularProgress /></Box>
  if (isError) return <Alert severity="error">Nexus does not answer. Start it, then load this page again</Alert>
  if (!person) return <LoginPage />
  return <HomePage person={person} />
}
