import {
  Alert, Box, Button, Chip, Paper, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography,
} from '@mui/material'
import { useQuery } from '@tanstack/react-query'
import { appUsage } from './api/consoleApi'

const number = (value) => value.toLocaleString('en-US')
const money = (value) => `$${Number(value).toFixed(6)}`
const seconds = (millis) => `${(millis / 1000).toFixed(1)} s`
const orDash = (value, format) => (value == null ? '–' : format(value))

export default function AppUsage({ appName }) {
  const { data: usage, isPending, isError, isFetching, refetch } = useQuery({
    queryKey: ['usage', appName],
    queryFn: () => appUsage(appName),
  })

  if (isPending) return <p>Loading...</p>
  if (isError) return <Alert severity="error">The usage of {appName} could not be loaded</Alert>

  return (
    <>
      <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, mb: 2 }}>
        <Typography variant="h5" component="h2">{usage.application}</Typography>
        <Button size="small" onClick={() => refetch()} disabled={isFetching}>Refresh</Button>
      </Box>

      <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 2, mb: 3 }}>
        <NumberCard label="Calls" value={number(usage.calls)} />
        <NumberCard label="Failed or rejected" value={number(usage.unsuccessful)} />
        <NumberCard label="Total cost" value={money(usage.costUsd)} />
        <NumberCard label="Average time" value={seconds(usage.averageLatencyMs)} />
      </Box>

      <Typography variant="h6" component="h3" gutterBottom>Last 20 calls</Typography>
      {usage.recentCalls.length === 0
        ? <Typography>No calls yet</Typography>
        : <CallTable calls={usage.recentCalls} />}
    </>
  )
}

function NumberCard({ label, value }) {
  return (
    <Paper variant="outlined" sx={{ p: 2, minWidth: 150 }}>
      <Typography variant="body2" color="text.secondary">{label}</Typography>
      <Typography variant="h5" component="p">{value}</Typography>
    </Paper>
  )
}

function CallTable({ calls }) {
  return (
    <TableContainer component={Paper} variant="outlined">
      <Table size="small">
        <TableHead>
          <TableRow>
            <TableCell>Time</TableCell>
            <TableCell>Use case</TableCell>
            <TableCell>Answered by</TableCell>
            <TableCell align="right">Tokens in / out</TableCell>
            <TableCell align="right">Cost</TableCell>
            <TableCell align="right">Time taken</TableCell>
            <TableCell>Status</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {calls.map((call, index) => (
            <TableRow key={`${call.time}-${index}`}>
              <TableCell sx={{ whiteSpace: 'nowrap' }}>{new Date(call.time).toLocaleString()}</TableCell>
              <TableCell>{call.useCase}</TableCell>
              <TableCell>{call.provider ?? '–'}</TableCell>
              <TableCell align="right">{orDash(call.inputTokens, number)} / {orDash(call.outputTokens, number)}</TableCell>
              <TableCell align="right">{orDash(call.costUsd, money)}</TableCell>
              <TableCell align="right">{orDash(call.latencyMs, seconds)}</TableCell>
              <TableCell>
                <Chip size="small" label={call.status} color={call.status === 'SUCCESS' ? 'success' : 'error'} variant="outlined" />
                {call.error && <Typography variant="caption" component="div">{call.error}</Typography>}
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </TableContainer>
  )
}
