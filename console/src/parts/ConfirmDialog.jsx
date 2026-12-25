import { useState } from 'react'
import { Alert, Button, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle } from '@mui/material'
import { errorText } from '../format'

// Asks first, then does it. It stays open and says why when Nexus refuses
export default function ConfirmDialog({ title, text, button, onConfirm, onClose }) {
  const [message, setMessage] = useState('')
  const [isSending, setIsSending] = useState(false)

  async function handleConfirm() {
    setMessage('')
    setIsSending(true)
    try {
      await onConfirm()
      onClose()
    } catch (error) {
      setMessage(errorText(error))
      setIsSending(false)
    }
  }

  return (
    <Dialog open onClose={onClose}>
      <DialogTitle>{title}</DialogTitle>
      <DialogContent>
        <DialogContentText>{text}</DialogContentText>
        {message && <Alert severity="error" sx={{ mt: 2 }}>{message}</Alert>}
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Cancel</Button>
        <Button variant="contained" onClick={handleConfirm} disabled={isSending}>{button}</Button>
      </DialogActions>
    </Dialog>
  )
}
