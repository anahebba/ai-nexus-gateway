import { useState } from 'react'
import {
  Alert, Box, Button, Chip, Dialog, DialogActions, DialogContent, DialogTitle, MenuItem, Snackbar, Table, TableBody,
  TableCell, TableContainer, TableHead, TableRow, TextField, Typography,
} from '@mui/material'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { addPerson, everybody, giveApp, switchPersonOff, switchPersonOn, takeApp } from '../api/consoleApi'
import { errorText } from '../format'
import ConfirmDialog from '../parts/ConfirmDialog'
import { PageTitle, Panel, WaitFor } from '../parts/Panel'

const roleText = {
  ADMIN: 'Sees every app and can change everything',
  DEVELOPER: 'Sees their apps and can switch prompts',
  VIEWER: 'Sees their apps and changes nothing',
  AUDITOR: 'Sees every app, person and change, and changes nothing',
}

export default function PeoplePage({ person, apps }) {
  const [isAdding, setIsAdding] = useState(false)
  const [toConfirm, setToConfirm] = useState(null)
  const [message, setMessage] = useState('')
  const queryClient = useQueryClient()
  const query = useQuery({ queryKey: ['people'], queryFn: everybody })
  const isAdmin = person.role === 'ADMIN'
  const reload = () => queryClient.invalidateQueries({ queryKey: ['people'] })

  async function change(action) {
    try {
      await action()
    } catch (error) {
      setMessage(errorText(error))
    }
    await reload()
  }

  return (
    <>
      <PageTitle title="People" text="Who may log in, and which apps they see. A change works at their next click.">
        {isAdmin && <Button variant="contained" onClick={() => setIsAdding(true)}>Add person</Button>}
      </PageTitle>
      <Panel>
        <WaitFor query={query}>
          {(people) => (
            <TableContainer>
              <Table>
                <TableHead><TableRow><TableCell>Person</TableCell><TableCell>Role</TableCell><TableCell>Apps</TableCell><TableCell /></TableRow></TableHead>
                <TableBody>
                  {people.map((one) => (
                    <TableRow key={one.email} sx={{ opacity: one.active ? 1 : 0.6 }}>
                      <TableCell>{one.email}{!one.active && <Typography variant="body2" color="textSecondary">Switched off</Typography>}</TableCell>
                      <TableCell>{roleName(one.role)}</TableCell>
                      <TableCell>{['ADMIN', 'AUDITOR'].includes(one.role) ? 'All apps'
                        : !isAdmin ? one.apps.join(', ') || 'None'
                        : <AppList person={one} apps={apps} onGive={(app) => change(() => giveApp(one.email, app))} onTake={(app) => change(() => takeApp(one.email, app))} />}
                      </TableCell>
                      <TableCell align="right">
                        {isAdmin && one.email !== person.email && (one.active
                          ? <Button size="small" color="error" onClick={() => setToConfirm(one)}>Switch off</Button>
                          : <Button size="small" onClick={() => change(() => switchPersonOn(one.email))}>Switch on</Button>)}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </WaitFor>
      </Panel>

      {isAdding && <AddPersonDialog onClose={() => setIsAdding(false)} onAdded={(email) => { setIsAdding(false); setMessage(`${email} can log in now`); reload() }} />}
      {toConfirm && <ConfirmDialog title={`Switch off ${toConfirm.email}?`} button="Switch off"
        text="They are logged out at their next click and cannot log in any more. You can switch them on again later."
        onConfirm={async () => { await switchPersonOff(toConfirm.email); await reload() }} onClose={() => setToConfirm(null)} />}
      <Snackbar anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }} open={message !== ''} autoHideDuration={5000} onClose={() => setMessage('')} message={message} />
    </>
  )
}

const roleName = (role) => role[0] + role.slice(1).toLowerCase()

function AppList({ person, apps, onGive, onTake }) {
  const missing = apps.filter((app) => !person.apps.includes(app))
  return (
    <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap', alignItems: 'center' }}>
      {person.apps.map((app) => <Chip key={app} label={app} onDelete={() => onTake(app)} />)}
      {missing.length > 0 && (
        <TextField select size="small" value="" label="Give an app" sx={{ minWidth: 140 }} onChange={(event) => onGive(event.target.value)}>
          {missing.map((app) => <MenuItem key={app} value={app}>{app}</MenuItem>)}
        </TextField>
      )}
    </Box>
  )
}

function AddPersonDialog({ onClose, onAdded }) {
  const [email, setEmail] = useState('')
  const [role, setRole] = useState('DEVELOPER')
  const [startPassword, setStartPassword] = useState('')
  const [message, setMessage] = useState('')

  async function handleSubmit(event) {
    event.preventDefault()
    try {
      await addPerson({ email, role, startPassword })
      onAdded(email)
    } catch (error) {
      setMessage(errorText(error))
    }
  }

  return (
    <Dialog open onClose={onClose} fullWidth maxWidth="xs" slotProps={{ paper: { component: 'form', onSubmit: handleSubmit } }}>
      <DialogTitle>Add person</DialogTitle>
      <DialogContent>
        <TextField label="Email" type="email" fullWidth required margin="dense" value={email} onChange={(event) => setEmail(event.target.value)} />
        <TextField label="Role" select fullWidth margin="dense" value={role} helperText={roleText[role]} onChange={(event) => setRole(event.target.value)}>
          {Object.keys(roleText).map((one) => <MenuItem key={one} value={one}>{roleName(one)}</MenuItem>)}
        </TextField>
        <TextField label="First password" type="password" autoComplete="new-password" fullWidth required margin="dense" value={startPassword}
          helperText="12 characters or more. Ask them to change it after the first login" onChange={(event) => setStartPassword(event.target.value)} />
        {message && <Alert severity="error" sx={{ mt: 1 }}>{message}</Alert>}
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Cancel</Button>
        <Button type="submit" variant="contained">Add person</Button>
      </DialogActions>
    </Dialog>
  )
}
