import { Box, Typography } from '@mui/material'

// Three lines that meet in one point: many apps, one place
export default function NexusLogo({ color = 'inherit' }) {
  return (
    <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.25, color }}>
      <svg width="30" height="26" viewBox="0 0 30 26" fill="none" aria-hidden="true">
        <path d="M2 4 C10 4 11 13 18 13 M2 22 C10 22 11 13 18 13 M2 13 H28" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" />
        <circle cx="18" cy="13" r="4.5" fill="#f08bb4" />
      </svg>
      <Typography component="span" sx={{ fontFamily: 'h1.fontFamily', fontSize: '1.2rem', fontWeight: 700 }}>AI Nexus</Typography>
    </Box>
  )
}
