import { useState } from 'react'
import { Alert, Box, Button, Paper, TextField, Typography } from '@mui/material'
import { useQueryClient } from '@tanstack/react-query'
import { logIn } from './api/consoleApi'
import { errorText } from './format'
import NexusLogo from './parts/NexusLogo'
import { menuColors } from './theme'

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
      setMessage(errorText(error))
    } finally {
      setIsSending(false)
    }
  }

  return (
    <Box sx={{ minHeight: '100vh', display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1.1fr 1fr' }, gridTemplateRows: { xs: 'auto 1fr', md: '1fr' } }}>
      <Box sx={{ bgcolor: menuColors.background, color: menuColors.text, p: { xs: 3, md: 6 }, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
        <NexusLogo />
        <Typography component="p" sx={{ fontFamily: 'h1.fontFamily', fontWeight: 700, fontSize: { xs: '1.6rem', md: '3rem' }, lineHeight: 1.08, letterSpacing: '-0.03em', mt: { xs: 2, md: 'auto' }, maxWidth: 460 }}>
          Every AI call takes one road.
        </Typography>
        <Box sx={{ display: { xs: 'none', md: 'block' }, mb: 'auto', mt: 4 }}><Roads /></Box>
      </Box>
      <Paper square sx={{ display: 'grid', placeItems: 'center', p: 3 }}>
        <Box component="form" onSubmit={handleSubmit} sx={{ width: '100%', maxWidth: 360 }}>
          <Typography variant="h1" sx={{ mb: 2 }}>Log in</Typography>
          <TextField label="Email" type="email" name="email" autoComplete="username" fullWidth required margin="normal"
            value={email} onChange={(event) => setEmail(event.target.value)} />
          <TextField label="Password" type="password" name="password" autoComplete="current-password" fullWidth required margin="normal"
            value={password} onChange={(event) => setPassword(event.target.value)} />
          {message && <Alert severity="error" sx={{ mt: 1 }}>{message}</Alert>}
          <Button type="submit" variant="contained" size="large" fullWidth sx={{ mt: 2 }} disabled={isSending}>Log in</Button>
        </Box>
      </Paper>
    </Box>
  )
}

// Many apps come in on the left, meet in Nexus, and go on to the AI
function Roads() {
  return (
    <svg viewBox="0 0 520 240" width="100%" style={{ maxWidth: 560 }} fill="none" aria-hidden="true">
      <g strokeWidth="7" strokeLinecap="round">
        <path d="M-60 30 C140 30 170 120 290 120" stroke="#f08bb4" />
        <path d="M-60 120 H290" stroke="#1fa79c" />
        <path d="M-60 210 C140 210 170 120 290 120" stroke="#e0a030" />
        <path d="M290 120 H500" stroke={menuColors.text} />
      </g>
      <circle cx="290" cy="120" r="24" fill={menuColors.background} stroke={menuColors.text} strokeWidth="7" />
      <circle cx="290" cy="120" r="8" fill="#f08bb4" />
    </svg>
  )
}
