import { Box, Typography } from '@mui/material'
import { money } from '../format'

export default function BudgetBar({ budget }) {
  const limit = Number(budget.limitUsd)
  const spent = Number(budget.spentUsd)
  const part = limit === 0 ? 1 : Math.min(1, spent / limit)
  const color = part >= 0.8 ? 'error.main' : 'primary.main'
  return (
    <Box>
      <Typography sx={{ fontFamily: 'h1.fontFamily', fontSize: '1.7rem', fontWeight: 700 }}>
        {money(spent)} <Typography component="span" color="textSecondary">of {money(limit)}</Typography>
      </Typography>
      <Box role="meter" aria-label="Budget used" aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(part * 100)}
        sx={{ height: 10, mt: 1, bgcolor: 'action.selected', borderRadius: 5, overflow: 'hidden' }}>
        <Box sx={{ width: `${part * 100}%`, minWidth: spent > 0 ? 4 : 0, height: '100%', bgcolor: color }} />
      </Box>
      <Typography variant="body2" color="textSecondary" sx={{ mt: 1 }}>
        {part >= 1 ? 'Used up. New AI calls are refused.' : part >= 0.8 ? 'Almost used up. Calls stop at the limit.' : 'Calls stop when the limit is reached.'}
      </Typography>
    </Box>
  )
}
