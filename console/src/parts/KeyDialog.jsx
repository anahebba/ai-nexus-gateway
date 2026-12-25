import { useState } from 'react'
import { Alert, Box, Button, Dialog, DialogActions, DialogContent, DialogTitle, Typography } from '@mui/material'

// The only time anybody sees this key, so a click outside must not close the window
export default function KeyDialog({ appName, apiKey, onClose }) {
  const [isCopied, setIsCopied] = useState(false)

  async function handleCopy() {
    await navigator.clipboard.writeText(apiKey)
    setIsCopied(true)
  }

  return (
    <Dialog open fullWidth maxWidth="sm">
      <DialogTitle>The key for {appName}</DialogTitle>
      <DialogContent>
        <Alert severity="warning" sx={{ mb: 2 }}>Copy it now. Nexus keeps only a fingerprint of it and cannot show it again.</Alert>
        <Code>{apiKey}</Code>
        <Typography sx={{ mt: 3, mb: 1 }}>The backend of the app sends the key with every call. Keep it out of Git and out of the browser.</Typography>
        <Code>{`POST ${window.location.origin}/v1/use-cases/{job name}/execute\nX-API-Key: the key\nContent-Type: application/json\n\n{"inputs": {"name of a blank": "its value"}}`}</Code>
      </DialogContent>
      <DialogActions>
        <Button onClick={handleCopy}>{isCopied ? 'Copied' : 'Copy key'}</Button>
        <Button variant="contained" onClick={onClose}>I saved the key</Button>
      </DialogActions>
    </Dialog>
  )
}

function Code({ children }) {
  return <Box component="pre" sx={{ m: 0, p: 1.5, bgcolor: 'background.default', borderRadius: 1, fontSize: 13, whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>{children}</Box>
}
