import { useState } from 'react'
import {
  Box, Button, Chip, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, ToggleButton, ToggleButtonGroup, Typography,
} from '@mui/material'
import { useQuery } from '@tanstack/react-query'
import { appUsage } from '../api/consoleApi'
import { money, number, orDash, providerName, seconds, time } from '../format'
import { PageTitle, Panel, WaitFor } from '../parts/Panel'

export default function CallsPage({ appName }) {
  const [which, setWhich] = useState('all')
  const query = useQuery({ queryKey: ['usage', appName], queryFn: () => appUsage(appName) })
  return (
    <>
      <PageTitle title="Calls" text={`The last 20 AI calls of ${appName}. Questions and answers are not kept in this list.`}>
        <ToggleButtonGroup size="small" exclusive value={which} onChange={(event, value) => value && setWhich(value)}>
          <ToggleButton value="all">All</ToggleButton>
          <ToggleButton value="failed">Failed</ToggleButton>
        </ToggleButtonGroup>
        <Button variant="outlined" onClick={() => query.refetch()} disabled={query.isFetching}>Refresh</Button>
      </PageTitle>
      <Panel>
        <WaitFor query={query}>
          {(usage) => <CallTable calls={usage.recentCalls.filter((call) => which === 'all' || call.status !== 'SUCCESS')} />}
        </WaitFor>
      </Panel>
    </>
  )
}

function CallTable({ calls }) {
  if (calls.length === 0) return <Typography color="textSecondary">Nothing here.</Typography>
  return (
    <TableContainer>
      <Table size="small">
        <TableHead>
          <TableRow>
            <TableCell>Time</TableCell><TableCell>AI job</TableCell><TableCell>Answered by</TableCell>
            <TableCell align="right">Tokens in</TableCell><TableCell align="right">Tokens out</TableCell>
            <TableCell align="right">Cost</TableCell><TableCell align="right">Time taken</TableCell><TableCell>Result</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {calls.map((call, index) => (
            <TableRow key={`${call.time}-${index}`} hover>
              <TableCell sx={{ whiteSpace: 'nowrap' }}>{time(call.time)}</TableCell>
              <TableCell>{call.useCase}</TableCell>
              <TableCell>{answeredBy(call)}</TableCell>
              <TableCell align="right">{orDash(call.inputTokens, number)}</TableCell>
              <TableCell align="right">{orDash(call.outputTokens, number)}</TableCell>
              <TableCell align="right">{orDash(call.costUsd, money)}</TableCell>
              <TableCell align="right">{call.latencyMs ? seconds(call.latencyMs) : '–'}</TableCell>
              <TableCell>
                {call.status === 'SUCCESS'
                  ? 'Answered'
                  : <Box><Chip size="small" color="error" variant="outlined" label={call.status === 'REJECTED' ? 'Rejected' : 'Failed'} />
                    <Typography variant="body2" color="textSecondary">{call.error}</Typography></Box>}
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </TableContainer>
  )
}

function answeredBy(call) {
  if (call.status !== 'SUCCESS') return '–'
  return call.latencyMs === 0 ? 'Saved answer' : providerName(call.provider)
}
