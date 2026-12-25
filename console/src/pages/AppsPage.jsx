import { useState } from 'react'
import { Box, Button, InputAdornment, Link, TextField, Typography } from '@mui/material'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { allApps, registerApp, replaceKey } from '../api/consoleApi'
import { number, orDash, time } from '../format'
import BudgetBar from '../parts/BudgetBar'
import ConfirmDialog from '../parts/ConfirmDialog'
import FormDialog from '../parts/FormDialog'
import KeyDialog from '../parts/KeyDialog'
import { PageTitle, Panel, WaitFor } from '../parts/Panel'
import { address } from '../usePage'

export default function AppsPage({ person }) {
  const [isRegistering, setIsRegistering] = useState(false)
  const [toReplace, setToReplace] = useState(null)
  const [newKey, setNewKey] = useState(null)
  const queryClient = useQueryClient()
  const query = useQuery({ queryKey: ['all-apps'], queryFn: allApps })
  const isAdmin = person.role === 'ADMIN'

  async function showKey(appName, apiKey) {
    setIsRegistering(false)
    setNewKey({ appName, apiKey })
    await queryClient.invalidateQueries({ queryKey: ['all-apps'] })
    queryClient.invalidateQueries({ queryKey: ['apps'] })
  }

  return (
    <>
      <PageTitle title="Apps" text="Every app that may ask Nexus. An app needs a key, a budget and at least one AI job.">
        {isAdmin && <Button variant="contained" onClick={() => setIsRegistering(true)}>Register app</Button>}
      </PageTitle>
      <WaitFor query={query}>
        {(apps) => apps.map((app) => (
          <Panel key={app.name} sx={{ mb: 2 }}>
            <Box sx={{ display: 'flex', gap: 2, alignItems: 'baseline', flexWrap: 'wrap', mb: 2 }}>
              <Typography variant="h2" sx={{ flexGrow: 1 }}><Link href={address('overview', app.name)} color="inherit" underline="hover">{app.name}</Link></Typography>
              <Link href={address('prompts', app.name)}>{app.aiJobs === 0 ? 'Add the first AI job' : `${app.aiJobs} AI ${app.aiJobs === 1 ? 'job' : 'jobs'}`}</Link>
              {isAdmin && <Button size="small" onClick={() => setToReplace(app)}>Replace key</Button>}
            </Box>
            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '2fr 1fr 1fr 1fr' }, gap: 3, alignItems: 'start' }}>
              <BudgetBar budget={{ limitUsd: app.budgetUsd, spentUsd: app.spentThisMonthUsd }} />
              <Fact name="Calls this month" value={number(app.callsThisMonth)} />
              <Fact name="Last call" value={app.lastCallAt ? time(app.lastCallAt) : 'None yet'} />
              <Fact name="Key made on" value={orDash(app.keyCreatedAt, time)} />
            </Box>
          </Panel>
        ))}
      </WaitFor>

      {isRegistering && <RegisterDialog onClose={() => setIsRegistering(false)} onRegistered={showKey} />}
      {toReplace && <ConfirmDialog title={`Replace the key of ${toReplace.name}?`} button="Replace key"
        text={`The old key stops working at once, so ${toReplace.name} gets no AI answers until you give it the new one.`}
        onConfirm={async () => showKey(toReplace.name, await replaceKey(toReplace.name))} onClose={() => setToReplace(null)} />}
      {newKey && <KeyDialog {...newKey} onClose={() => setNewKey(null)} />}
    </>
  )
}

function Fact({ name, value }) {
  return <Box><Typography variant="body2" color="textSecondary">{name}</Typography><Typography sx={{ fontWeight: 600 }}>{value}</Typography></Box>
}

function RegisterDialog({ onClose, onRegistered }) {
  const [name, setName] = useState('')
  const [budget, setBudget] = useState('1')
  return (
    <FormDialog title="Register app" button="Register app" onClose={onClose}
      onSave={async () => onRegistered(name, await registerApp(name, Number(budget)))}>
      <TextField label="Name" fullWidth required margin="dense" value={name} helperText="Small letters, numbers and dashes, like leave-app" onChange={(event) => setName(event.target.value)} />
      <TextField label="Monthly budget" type="number" fullWidth required margin="dense" value={budget} onChange={(event) => setBudget(event.target.value)}
        slotProps={{ htmlInput: { min: 0, max: 1000, step: 0.01 }, input: { startAdornment: <InputAdornment position="start">$</InputAdornment> } }} />
    </FormDialog>
  )
}
