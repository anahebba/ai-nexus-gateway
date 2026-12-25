import { useState } from 'react'
import { Alert, Button, Paper, TextField, Typography } from '@mui/material'
import { useQueryClient } from '@tanstack/react-query'
import { logIn } from './api/consoleApi'

export default function LoginPage() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [message, setMessage] = useState('')
  const [isSending, setIsSending] = useState(false)
  const queryClient = useQueryClient()

  async function handleSubmit(event) {
    event.preventDefault()
    setMessage('')
    setIsSending(true)
    try {
      await logIn(email, password)
      await queryClient.invalidateQueries({ queryKey: ['me'] })
    } catch (error) {
      setMessage(error.response?.data?.message ?? 'Nexus does not answer')
    } finally {
      setIsSending(false)
    }
  }

  return (
    <Paper sx={{ maxWidth: 360, mx: 'auto', mt: 12, p: 4 }}>
      <Typography variant="h5" component="h1">AI Nexus</Typography>
      <form onSubmit={handleSubmit}>
        <TextField label="Email" type="email" name="email" autoComplete="username"
          fullWidth required margin="normal"
          value={email} onChange={(event) => setEmail(event.target.value)} />
        <TextField label="Password" type="password" name="password" autoComplete="current-password"
          fullWidth required margin="normal"
          value={password} onChange={(event) => setPassword(event.target.value)} />
        {message && <Alert severity="error">{message}</Alert>}
        <Button type="submit" variant="contained" fullWidth sx={{ mt: 2 }} disabled={isSending}>
          Log in
        </Button>
      </form>
    </Paper>
  )
}
