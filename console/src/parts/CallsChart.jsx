import { useState } from 'react'
import { Box, Button, Table, TableBody, TableCell, TableHead, TableRow, Tooltip, Typography } from '@mui/material'
import { money, number } from '../format'

const dayName = (day) => new Date(`${day}T00:00`).toLocaleDateString([], { day: 'numeric', month: 'short' })

// One bar for each day: answered calls, with the failed ones on top
export default function CallsChart({ days }) {
  const [asTable, setAsTable] = useState(false)
  const highest = Math.max(1, ...days.map((day) => day.calls))
  const total = days.reduce((sum, day) => sum + day.calls, 0)

  return (
    <Box>
      <Box sx={{ display: 'flex', alignItems: 'baseline', gap: 2, flexWrap: 'wrap', mb: 2 }}>
        <Typography variant="h2" sx={{ flexGrow: 1 }}>Calls in the last 14 days</Typography>
        <Legend color="route.main" text="Answered" />
        <Legend color="error.main" text="Failed or rejected" />
        <Button size="small" onClick={() => setAsTable(!asTable)}>{asTable ? 'Show chart' : 'Show numbers'}</Button>
      </Box>

      {asTable ? <DayTable days={days} /> : total === 0
        ? <Typography color="textSecondary" sx={{ py: 8 }}>No calls in these 14 days. They appear here after the first one.</Typography>
        : (
          <Box sx={{ position: 'relative', pt: 2 }}>
            <Typography variant="caption" color="textSecondary" sx={{ position: 'absolute', top: -4, left: 0 }}>{number(highest)}</Typography>
            <Box sx={{ display: 'flex', alignItems: 'flex-end', gap: '4px', height: 215, borderTop: 1, borderBottom: 1, borderColor: 'divider' }}>
              {days.map((day) => (
                <Tooltip key={day.day} arrow title={`${dayName(day.day)}: ${number(day.calls)} calls, ${number(day.failed)} failed, ${money(day.costUsd)}`}>
                  <Box tabIndex={0} aria-label={`${dayName(day.day)}: ${day.calls} calls, ${day.failed} failed`}
                    sx={{ flex: 1, height: '100%', display: 'flex', flexDirection: 'column', justifyContent: 'flex-end', alignItems: 'center', gap: '2px', '&:hover, &:focus-visible': { bgcolor: 'action.hover' } }}>
                    <Bar size={day.failed / highest} color="error.main" round />
                    <Bar size={(day.calls - day.failed) / highest} color="route.main" round={day.failed === 0} />
                  </Box>
                </Tooltip>
              ))}
            </Box>
            <Box sx={{ display: 'flex', justifyContent: 'space-between', mt: 0.5 }}>
              {[0, 6, 13].map((index) => (
                <Typography key={index} variant="caption" color="textSecondary">{dayName(days[index].day)}</Typography>
              ))}
            </Box>
          </Box>
        )}
    </Box>
  )
}

function Bar({ size, color, round }) {
  if (size === 0) return null
  return <Box sx={{ width: '70%', maxWidth: 24, height: `${size * 96}%`, minHeight: 3, bgcolor: color, borderRadius: round ? '4px 4px 0 0' : 0 }} />
}

function Legend({ color, text }) {
  return (
    <Box sx={{ display: 'flex', alignItems: 'center', gap: 0.75 }}>
      <Box sx={{ width: 10, height: 10, borderRadius: '2px', bgcolor: color }} />
      <Typography variant="body2" color="textSecondary">{text}</Typography>
    </Box>
  )
}

function DayTable({ days }) {
  return (
    <Table size="small">
      <TableHead>
        <TableRow><TableCell>Day</TableCell><TableCell align="right">Calls</TableCell><TableCell align="right">Failed</TableCell><TableCell align="right">Cost</TableCell></TableRow>
      </TableHead>
      <TableBody>
        {days.map((day) => (
          <TableRow key={day.day}>
            <TableCell>{dayName(day.day)}</TableCell><TableCell align="right">{number(day.calls)}</TableCell>
            <TableCell align="right">{number(day.failed)}</TableCell><TableCell align="right">{money(day.costUsd)}</TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  )
}
