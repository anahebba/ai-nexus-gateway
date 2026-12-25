import { useState } from 'react'
import { Button, MenuItem, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, TextField, Typography } from '@mui/material'
import { useQuery } from '@tanstack/react-query'
import { latestActivity } from '../api/consoleApi'
import { orDash, time } from '../format'
import { downloadCsv } from '../parts/downloadCsv'
import { PageTitle, Panel, WaitFor } from '../parts/Panel'

const actionText = {
  PROMPT_VERSION_SWITCHED: 'Switched a prompt',
  BUDGET_CHANGED: 'Changed a budget',
  APP_REGISTERED: 'Registered an app',
  KEY_REPLACED: 'Replaced a key',
  AI_JOB_ADDED: 'Added an AI job',
  PROMPT_ADDED: 'Wrote a prompt',
  BACKUP_CHANGED: 'Changed a backup',
  PERSON_ADDED: 'Added a person',
  APP_GIVEN: 'Gave access to an app',
  APP_TAKEN: 'Took access to an app away',
  PERSON_SWITCHED_OFF: 'Switched a person off',
  PERSON_SWITCHED_ON: 'Switched a person on',
  PASSWORD_CHANGED: 'Changed their password',
}

export default function ActivityPage() {
  const query = useQuery({ queryKey: ['activity'], queryFn: latestActivity })
  const [app, setApp] = useState('')
  const [who, setWho] = useState('')
  const all = query.data ?? []
  const shown = all.filter((entry) => (!app || entry.application === app) && (!who || person(entry) === who))

  function handleDownload() {
    downloadCsv('nexus-activity.csv', [['Time', 'Who', 'What', 'App', 'Changed', 'Before', 'After'],
      ...shown.map((entry) => [entry.happenedAt, person(entry), entry.action, entry.application, entry.changedItem, entry.oldValue, entry.newValue])])
  }

  return (
    <>
      <PageTitle title="Activity" text="Who changed what. Nobody can edit or delete these records in Nexus.">
        <Filter label="App" value={app} values={all.map((entry) => entry.application)} onChange={setApp} />
        <Filter label="Who" value={who} values={all.map(person)} onChange={setWho} />
        <Button variant="outlined" onClick={handleDownload} disabled={shown.length === 0}>Download</Button>
      </PageTitle>
      <Panel>
        <WaitFor query={query}>
          {() => shown.length === 0 ? <Typography color="textSecondary">No changes yet.</Typography> : (
            <TableContainer>
              <Table size="small">
                <TableHead>
                  <TableRow><TableCell>Time</TableCell><TableCell>Who</TableCell><TableCell>What</TableCell><TableCell>App</TableCell><TableCell>Changed</TableCell><TableCell>Before</TableCell><TableCell>After</TableCell></TableRow>
                </TableHead>
                <TableBody>
                  {shown.map((entry, index) => (
                    <TableRow key={`${entry.happenedAt}-${index}`} hover>
                      <TableCell sx={{ whiteSpace: 'nowrap' }}>{time(entry.happenedAt)}</TableCell>
                      <TableCell>{person(entry)}</TableCell>
                      <TableCell>{actionText[entry.action] ?? entry.action}</TableCell>
                      <TableCell>{orDash(entry.application)}</TableCell>
                      <TableCell>{entry.changedItem}</TableCell>
                      <TableCell>{orDash(entry.oldValue)}</TableCell>
                      <TableCell>{entry.newValue}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </WaitFor>
      </Panel>
    </>
  )
}

const person = (entry) => entry.changedBy ?? 'Admin key'

function Filter({ label, value, values, onChange }) {
  const choices = [...new Set(values.filter(Boolean))].sort()
  return (
    <TextField select size="small" label={label} value={value} sx={{ minWidth: 130 }} onChange={(event) => onChange(event.target.value)}>
      <MenuItem value="">All</MenuItem>
      {choices.map((one) => <MenuItem key={one} value={one}>{one}</MenuItem>)}
    </TextField>
  )
}
