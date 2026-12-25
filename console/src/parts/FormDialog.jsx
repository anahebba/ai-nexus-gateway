import { useState } from 'react'
import { Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle } from '@mui/material'
import { errorText } from '../format'

// A form in a small window. It stays open and says why when Nexus refuses
export default function FormDialog({ title, button, maxWidth = 'xs', onSave, onClose, children }) {
  const [message, setMessage] = useState('')
  const [isSending, setIsSending] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    setMessage('')
    setIsSending(true)
    try {
      await onSave()
    } catch (error) {
      setMessage(errorText(error))
      setIsSending(false)
    }
  }

  return (
    <Dialog open onClose={onClose} fullWidth maxWidth={maxWidth} slotProps={{ paper: { component: 'form', onSubmit: handleSubmit } }}>
      <DialogTitle>{title}</DialogTitle>
      <DialogContent>
        {children}
        {message && <Alert severity="error" sx={{ mt: 1 }}>{message}</Alert>}
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Cancel</Button>
        <Button type="submit" variant="contained" disabled={isSending}>{button}</Button>
      </DialogActions>
    </Dialog>
  )
}
