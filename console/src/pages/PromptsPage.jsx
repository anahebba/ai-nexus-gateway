import { useState } from 'react'
import { Alert, Box, Button, Chip, Snackbar, Typography } from '@mui/material'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { allModels, appPrompts, switchPrompt } from '../api/consoleApi'
import { providerName } from '../format'
import { AddAiJobDialog, AddPromptDialog, BackupDialog } from '../parts/AiJobDialogs'
import ConfirmDialog from '../parts/ConfirmDialog'
import { PageTitle, Panel, WaitFor } from '../parts/Panel'

export default function PromptsPage({ appName, person }) {
  const [chosen, setChosen] = useState(null)
  const [form, setForm] = useState(null)
  const [done, setDone] = useState('')
  const queryClient = useQueryClient()
  const query = useQuery({ queryKey: ['prompts', appName], queryFn: () => appPrompts(appName) })
  const models = useQuery({ queryKey: ['models'], queryFn: allModels }).data ?? []
  const isAdmin = person.role === 'ADMIN'
  const mayWrite = isAdmin || person.role === 'DEVELOPER'

  async function handleSaved(message) {
    setForm(null)
    setDone(message)
    await queryClient.invalidateQueries({ queryKey: ['prompts', appName] })
    queryClient.invalidateQueries({ queryKey: ['overview', appName] })
  }

  async function handleSwitch() {
    await switchPrompt(appName, chosen.useCase, chosen.version)
    await queryClient.invalidateQueries({ queryKey: ['prompts', appName] })
    queryClient.invalidateQueries({ queryKey: ['overview', appName] })
    setDone(`${chosen.useCase} now uses version ${chosen.version}`)
  }

  return (
    <>
      <PageTitle title="Prompts" text="The text that is sent to the AI for each job. A switch works from the next call on, without a restart.">
        {isAdmin && models.length > 0 && <Button variant="contained" onClick={() => setForm({ type: 'job' })}>Add AI job</Button>}
      </PageTitle>
      <WaitFor query={query}>
        {(setups) => setups.length === 0
          ? <Alert severity="info">This app has no AI jobs yet.</Alert>
          : Object.entries(Object.groupBy(setups, (setup) => setup.useCase)).map(([useCase, versions]) => (
            <Panel key={useCase} title={useCase} sx={{ mb: 2 }}>
              {versions[0].description && <Typography color="textSecondary" sx={{ mt: -1.5, mb: 2 }}>{versions[0].description}</Typography>}
              {versions.map((setup) => (
                <Version key={`${setup.version}-${setup.model}`} setup={setup} canSwitch={mayWrite} onChoose={() => setChosen(setup)} />
              ))}
              <Box sx={{ display: 'flex', gap: 1, mt: 2 }}>
                {mayWrite && <Button size="small" onClick={() => setForm({ type: 'prompt', latest: versions[0] })}>Write a new version</Button>}
                {isAdmin && <Button size="small" onClick={() => setForm({ type: 'backup', setup: versions[0] })}>Change backup</Button>}
              </Box>
            </Panel>
          ))}
      </WaitFor>

      {form?.type === 'job' && <AddAiJobDialog appName={appName} models={models} onDone={handleSaved} onClose={() => setForm(null)} />}
      {form?.type === 'prompt' && <AddPromptDialog appName={appName} latest={form.latest} onDone={handleSaved} onClose={() => setForm(null)} />}
      {form?.type === 'backup' && <BackupDialog appName={appName} setup={form.setup} models={models} onDone={handleSaved} onClose={() => setForm(null)} />}
      {chosen && <ConfirmDialog title={`Use version ${chosen.version}?`} button={`Use version ${chosen.version}`}
        text={`From the next call on, ${chosen.useCase} in ${appName} uses this prompt. You can switch back at any time.`}
        onConfirm={handleSwitch} onClose={() => setChosen(null)} />}
      <Snackbar anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }} open={done !== ''} autoHideDuration={4000} onClose={() => setDone('')} message={done} />
    </>
  )
}

function Version({ setup, canSwitch, onChoose }) {
  return (
    <Box sx={{ py: 2, pl: 2, borderLeft: 4, borderColor: setup.active ? 'route.main' : 'divider', '& + &': { mt: 1.5 } }}>
      <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, flexWrap: 'wrap', mb: 1 }}>
        <Typography sx={{ fontWeight: 650 }}>Version {setup.version}</Typography>
        <Typography variant="body2" color="textSecondary" sx={{ flexGrow: 1 }}>
          {setup.model}, up to {setup.maxTokens} tokens
          {setup.backupProvider ? `, backup ${providerName(setup.backupProvider)}` : ', no backup'}
        </Typography>
        {setup.active ? <Chip size="small" label="In use" sx={{ bgcolor: 'route.main', color: '#fff' }} />
          : canSwitch && <Button size="small" variant="outlined" onClick={onChoose}>Use this version</Button>}
      </Box>
      {setup.systemPrompt && <Typography variant="body2" color="textSecondary" sx={{ mb: 1, maxWidth: '75ch' }}>{setup.systemPrompt}</Typography>}
      <Typography sx={{ maxWidth: '75ch', whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>{withBlanks(setup.userPrompt)}</Typography>
    </Box>
  )
}

// Shows {{country}} as a colored blank, so it is easy to see what the app fills in
function withBlanks(text) {
  return text.split(/(\{\{.*?\}\})/).map((part, index) => part.startsWith('{{')
    ? <Box key={index} component="span" sx={{ color: 'primary.main', fontWeight: 600 }}>{part.slice(2, -2)}</Box>
    : part)
}
