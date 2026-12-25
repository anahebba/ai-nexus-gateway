import { useState } from 'react'
import { Box, Button, InputAdornment, Snackbar, TextField, Typography } from '@mui/material'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { appOverview, changeBudget } from '../api/consoleApi'
import { money } from '../format'
import BudgetBar from '../parts/BudgetBar'
import ConfirmDialog from '../parts/ConfirmDialog'
import { PageTitle, Panel, WaitFor } from '../parts/Panel'

export default function BudgetPage({ appName, person }) {
  const [typed, setTyped] = useState('')
  const [isAsking, setIsAsking] = useState(false)
  const [done, setDone] = useState('')
  const queryClient = useQueryClient()
  const query = useQuery({ queryKey: ['overview', appName], queryFn: () => appOverview(appName) })

  async function handleChange(oldBudget) {
    try {
      await changeBudget(appName, oldBudget, Number(typed))
      setDone(`The budget is now ${money(typed)}`)
      setTyped('')
    } finally {
      await queryClient.invalidateQueries({ queryKey: ['overview', appName] })
    }
  }

  return (
    <>
      <PageTitle title="Budget" text={`The most that ${appName} may spend on AI in one month.`} />
      <WaitFor query={query}>
        {({ budget }) => (
          <Panel sx={{ maxWidth: 560 }}>
            <BudgetBar budget={budget} />
            {person.role === 'ADMIN'
              ? (
                <Box component="form" sx={{ display: 'flex', gap: 1.5, mt: 4, alignItems: 'flex-start' }}
                  onSubmit={(event) => { event.preventDefault(); setIsAsking(true) }}>
                  <TextField label="New monthly budget" type="number" size="small" required value={typed} onChange={(event) => setTyped(event.target.value)}
                    slotProps={{ htmlInput: { min: 0, max: 1000, step: 0.01 }, input: { startAdornment: <InputAdornment position="start">$</InputAdornment> } }} />
                  <Button type="submit" variant="contained">Change budget</Button>
                </Box>
              )
              : <Typography sx={{ mt: 3 }}>Only an admin can change the budget.</Typography>}
            {isAsking && <ConfirmDialog title="Change the budget?" button="Change budget"
              text={changeText(appName, budget, typed)}
              onConfirm={() => handleChange(budget.limitUsd)} onClose={() => setIsAsking(false)} />}
          </Panel>
        )}
      </WaitFor>
      <Snackbar anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }} open={done !== ''} autoHideDuration={4000} onClose={() => setDone('')} message={done} />
    </>
  )
}

function changeText(appName, budget, typed) {
  const text = `From ${money(budget.limitUsd)} to ${money(typed)} a month.`
  return Number(typed) <= Number(budget.spentUsd)
    ? `${text} ${appName} has already spent ${money(budget.spentUsd)}, so its AI calls will stop at once.`
    : text
}
