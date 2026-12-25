import { useState } from 'react'
import {
  Alert, Box, Chip, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, ToggleButton, ToggleButtonGroup, Typography,
} from '@mui/material'
import { useQuery } from '@tanstack/react-query'
import { securityReport } from '../api/consoleApi'
import { number, time } from '../format'
import { PageTitle, Panel, WaitFor } from '../parts/Panel'

const resultText = { LOGGED_IN: 'Logged in', WRONG_PASSWORD: 'Wrong email or password', LOCKED: 'Locked for 15 minutes' }

export default function SecurityPage() {
  const query = useQuery({ queryKey: ['security'], queryFn: securityReport })
  return (
    <>
      <PageTitle title="Security" text="Who logged in, who tried to, and which calls Nexus stopped. Logins are kept for 90 days." />
      <WaitFor query={query}>
        {({ logins, stoppedCalls }) => (
          <Box sx={{ display: 'grid', gap: 2 }}>
            <Panel title="Calls stopped in the last 7 days"><StoppedCalls stoppedCalls={stoppedCalls} /></Panel>
            <Logins logins={logins} />
          </Box>
        )}
      </WaitFor>
    </>
  )
}

function StoppedCalls({ stoppedCalls }) {
  if (stoppedCalls.length === 0) return <Typography color="textSecondary">Nexus stopped no calls.</Typography>
  return (
    <TableContainer>
      <Table size="small">
        <TableHead><TableRow><TableCell>App</TableCell><TableCell>Why</TableCell><TableCell align="right">Calls</TableCell><TableCell>Last time</TableCell></TableRow></TableHead>
        <TableBody>
          {stoppedCalls.map((one) => (
            <TableRow key={one.application + one.reason}>
              <TableCell>{one.application}</TableCell><TableCell>{one.reason}</TableCell>
              <TableCell align="right">{number(one.calls)}</TableCell><TableCell sx={{ whiteSpace: 'nowrap' }}>{time(one.lastAt)}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </TableContainer>
  )
}

function Logins({ logins }) {
  const [which, setWhich] = useState('all')
  const locks = logins.filter((one) => one.result === 'LOCKED').length
  const shown = logins.filter((one) => which === 'all' || one.result !== 'LOGGED_IN')
  return (
    <Panel>
      <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, flexWrap: 'wrap', mb: 2 }}>
        <Typography variant="h2" sx={{ flexGrow: 1 }}>The last 100 logins</Typography>
        <ToggleButtonGroup size="small" exclusive value={which} onChange={(event, value) => value && setWhich(value)}>
          <ToggleButton value="all">All</ToggleButton><ToggleButton value="refused">Refused</ToggleButton>
        </ToggleButtonGroup>
      </Box>
      {locks > 0 && <Alert severity="warning" sx={{ mb: 2 }}>{locks === 1 ? 'One address was' : `${locks} times an address was`} locked because of too many wrong passwords.</Alert>}
      {shown.length === 0 ? <Typography color="textSecondary">Nothing here.</Typography> : (
        <TableContainer>
          <Table size="small">
            <TableHead><TableRow><TableCell>Time</TableCell><TableCell>Email typed</TableCell><TableCell>Address</TableCell><TableCell>Result</TableCell></TableRow></TableHead>
            <TableBody>
              {shown.map((one, index) => (
                <TableRow key={`${one.happenedAt}-${index}`}>
                  <TableCell sx={{ whiteSpace: 'nowrap' }}>{time(one.happenedAt)}</TableCell>
                  <TableCell sx={{ overflowWrap: 'anywhere' }}>{one.email}</TableCell><TableCell>{one.address}</TableCell>
                  <TableCell>{one.result === 'LOGGED_IN' ? resultText.LOGGED_IN : <Chip size="small" color="error" variant={one.result === 'LOCKED' ? 'filled' : 'outlined'} label={resultText[one.result]} />}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}
    </Panel>
  )
}
