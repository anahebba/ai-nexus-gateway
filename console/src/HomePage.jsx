import { useState } from 'react'
import {
  Alert, AppBar, Box, Button, List, ListItemButton, ListItemText, ListSubheader, Toolbar, Typography,
} from '@mui/material'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { forgetPerson, logOut, myApps } from './api/consoleApi'
import AppUsage from './AppUsage'

export default function HomePage({ person }) {
  const [clickedApp, setClickedApp] = useState(null)
  const [message, setMessage] = useState('')
  const queryClient = useQueryClient()
  const { data: apps = [], isPending, isError } = useQuery({ queryKey: ['apps'], queryFn: myApps })
  const shownApp = clickedApp ?? apps[0]

  async function handleLogOut() {
    try {
      await logOut()
      forgetPerson(queryClient)
    } catch {
      setMessage('You are still logged in. Please try again')
    }
  }

  return (
    <>
      <AppBar position="static">
        <Toolbar sx={{ gap: 2 }}>
          <Typography variant="h6" component="h1" sx={{ flexGrow: 1 }}>AI Nexus</Typography>
          <Typography variant="body2">{person.email} · {person.role}</Typography>
          <Button color="inherit" onClick={handleLogOut}>Log out</Button>
        </Toolbar>
      </AppBar>
      {message && <Alert severity="error">{message}</Alert>}

      <Box sx={{ display: 'flex', flexDirection: { xs: 'column', md: 'row' } }}>
        <List sx={{ width: { md: 220 }, flexShrink: 0 }} subheader={<ListSubheader>My apps</ListSubheader>}>
          {apps.map((app) => (
            <ListItemButton key={app} selected={app === shownApp} onClick={() => setClickedApp(app)}>
              <ListItemText primary={app} />
            </ListItemButton>
          ))}
        </List>
        <Box component="main" sx={{ flexGrow: 1, minWidth: 0, p: 3 }}>
          {isPending && <p>Loading...</p>}
          {isError && <Alert severity="error">Your apps could not be loaded</Alert>}
          {!isPending && !isError && apps.length === 0 &&
            <Alert severity="info">You have no apps yet. Please ask an admin</Alert>}
          {shownApp && <AppUsage appName={shownApp} />}
        </Box>
      </Box>
    </>
  )
}
