import { Box, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography } from '@mui/material'
import { useQuery } from '@tanstack/react-query'
import { appOverview } from '../api/consoleApi'
import { money, number, providerName, seconds } from '../format'
import BudgetBar from '../parts/BudgetBar'
import CallsChart from '../parts/CallsChart'
import { PageTitle, Panel, WaitFor } from '../parts/Panel'
import RouteMap from '../parts/RouteMap'

export default function OverviewPage({ appName }) {
  const query = useQuery({ queryKey: ['overview', appName], queryFn: () => appOverview(appName) })
  return (
    <>
      <PageTitle title={appName} text="Where its AI calls go, how many there are, and what they cost." />
      <WaitFor query={query}>{(overview) => <Overview appName={appName} overview={overview} />}</WaitFor>
    </>
  )
}

function Overview({ appName, overview }) {
  const mainProviders = new Set(overview.routes.map((route) => route.provider))
  const realAnswers = overview.answeredBy.reduce((sum, one) => sum + one.calls, 0)
  return (
    <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: 'minmax(0, 1fr)', lg: 'minmax(0, 2fr) minmax(0, 1fr)' } }}>
      <Panel sx={{ gridColumn: '1 / -1' }}><RouteMap appName={appName} routes={overview.routes} /></Panel>

      <Panel><CallsChart days={overview.days} /></Panel>
      <Panel title="Budget this month">
        <BudgetBar budget={overview.budget} />
        <Typography variant="h2" sx={{ mt: 4, mb: 1 }}>Who answered</Typography>
        {realAnswers === 0 && <Typography color="textSecondary">No AI was asked in the last 14 days.</Typography>}
        {overview.answeredBy.map((one) => (
          <Share key={one.provider} name={providerName(one.provider)} calls={one.calls} total={realAnswers}
            color={mainProviders.has(one.provider) ? 'route.main' : 'route.backup'} />
        ))}
        {overview.savedAnswers > 0 &&
          <Typography color="textSecondary" sx={{ mt: 1.5 }}>{number(overview.savedAnswers)} more came from saved answers and cost nothing.</Typography>}
      </Panel>

      <Panel title="AI jobs in the last 14 days" sx={{ gridColumn: '1 / -1' }}>
        {overview.useCases.length === 0 ? <Typography color="textSecondary">No calls yet.</Typography> : <JobTable jobs={overview.useCases} />}
      </Panel>
    </Box>
  )
}

function Share({ name, calls, total, color }) {
  return (
    <Box sx={{ mb: 1.25 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between' }}><span>{name}</span><span>{number(calls)}</span></Box>
      <Box sx={{ height: 8, mt: 0.5, width: `${Math.max(2, (calls / total) * 100)}%`, bgcolor: color, borderRadius: '0 4px 4px 0' }} />
    </Box>
  )
}

function JobTable({ jobs }) {
  return (
    <TableContainer>
      <Table size="small">
        <TableHead>
          <TableRow>
            <TableCell>AI job</TableCell><TableCell align="right">Calls</TableCell><TableCell align="right">Failed</TableCell>
            <TableCell align="right">Average time</TableCell><TableCell align="right">Cost</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {jobs.map((job) => (
            <TableRow key={job.useCase}>
              <TableCell>{job.useCase}</TableCell><TableCell align="right">{number(job.calls)}</TableCell>
              <TableCell align="right">{number(job.failed)}</TableCell>
              <TableCell align="right">{job.averageMs > 0 ? seconds(job.averageMs) : '–'}</TableCell>
              <TableCell align="right">{money(job.costUsd)}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </TableContainer>
  )
}
