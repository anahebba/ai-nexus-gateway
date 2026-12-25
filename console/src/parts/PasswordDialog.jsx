import { useState } from 'react'
import { Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle, TextField } from '@mui/material'
import { changePassword } from '../api/consoleApi'
import { errorText } from '../format'

export default function PasswordDialog({ onClose, onChanged }) {
  const [current, setCurrent] = useState('')
  const [next, setNext] = useState('')
  const [message, setMessage] = useState('')

  async function handleSubmit(event) {
    event.preventDefault()
    try {
      await changePassword(current, next)
      onChanged()
    } catch (error) {
      setMessage(errorText(error))
    }
  }

  return (
    <Dialog open onClose={onClose} slotProps={{ paper: { component: 'form', onSubmit: handleSubmit } }}>
      <DialogTitle>Change password</DialogTitle>
      <DialogContent>
        <TextField label="Current password" type="password" autoComplete="current-password" fullWidth required margin="dense"
          value={current} onChange={(event) => setCurrent(event.target.value)} />
        <TextField label="New password" type="password" autoComplete="new-password" fullWidth required margin="dense"
          helperText="12 characters or more" value={next} onChange={(event) => setNext(event.target.value)} />
        {message && <Alert severity="error" sx={{ mt: 1 }}>{message}</Alert>}
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Cancel</Button>
        <Button type="submit" variant="contained">Change password</Button>
      </DialogActions>
    </Dialog>
  )
}
