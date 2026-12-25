import { useState } from 'react'
import { TextField } from '@mui/material'
import { addAiJob, addPrompt, changeBackup } from '../api/consoleApi'
import FormDialog from './FormDialog'
import ModelSelect from './ModelSelect'

const blankHint = 'Write {{name}} where the app fills in a value'

function PromptFields({ systemPrompt, userPrompt, onChange }) {
  return (
    <>
      <TextField label="Rules for the AI" fullWidth multiline minRows={2} margin="dense" value={systemPrompt} onChange={(event) => onChange({ systemPrompt: event.target.value })} />
      <TextField label="Prompt" fullWidth multiline minRows={4} margin="dense" required helperText={blankHint} value={userPrompt} onChange={(event) => onChange({ userPrompt: event.target.value })} />
    </>
  )
}

export function AddAiJobDialog({ appName, models, onDone, onClose }) {
  const [job, setJob] = useState({ useCase: '', description: '', systemPrompt: '', userPrompt: '', maxTokens: 1000, main: models[0], backup: null })
  const change = (part) => setJob((old) => ({ ...old, ...part }))

  async function handleSave() {
    const { main, backup, ...rest } = job
    await addAiJob(appName, {
      ...rest, maxTokens: Number(job.maxTokens), provider: main.provider, model: main.model,
      backupProvider: backup?.provider ?? null, backupModel: backup?.model ?? null,
    })
    onDone(`${job.useCase} is ready to use`)
  }

  return (
    <FormDialog title={`Add an AI job to ${appName}`} button="Add AI job" maxWidth="sm" onSave={handleSave} onClose={onClose}>
      <TextField label="Job name" fullWidth required margin="dense" value={job.useCase} helperText="Two parts with a dot, like leave.summary. The app calls the job by this name" onChange={(event) => change({ useCase: event.target.value })} />
      <TextField label="What it does" fullWidth margin="dense" value={job.description} onChange={(event) => change({ description: event.target.value })} />
      <PromptFields {...job} onChange={change} />
      <ModelSelect label="Main model" models={models} chosen={job.main} onChange={(main) => main && change({ main })} />
      <ModelSelect label="Backup model" models={models} chosen={job.backup} emptyText="No backup" onChange={(backup) => change({ backup })} helperText="Answers when the main one is down" />
      <TextField label="Longest answer in tokens" type="number" fullWidth required margin="dense" value={job.maxTokens} onChange={(event) => change({ maxTokens: event.target.value })} slotProps={{ htmlInput: { min: 1, max: 8000 } }} />
    </FormDialog>
  )
}

export function AddPromptDialog({ appName, latest, onDone, onClose }) {
  const [prompt, setPrompt] = useState({ systemPrompt: latest.systemPrompt ?? '', userPrompt: latest.userPrompt })

  async function handleSave() {
    await addPrompt(appName, { useCase: latest.useCase, ...prompt })
    onDone('The new version is saved. It is not in use yet')
  }

  return (
    <FormDialog title={`New version for ${latest.useCase}`} button="Save version" maxWidth="sm" onSave={handleSave} onClose={onClose}>
      <PromptFields {...prompt} onChange={(part) => setPrompt((old) => ({ ...old, ...part }))} />
    </FormDialog>
  )
}

export function BackupDialog({ appName, setup, models, onDone, onClose }) {
  const [backup, setBackup] = useState(setup.backupProvider ? { provider: setup.backupProvider, model: setup.backupModel } : null)

  async function handleSave() {
    await changeBackup(appName, { useCase: setup.useCase, backupProvider: backup?.provider ?? null, backupModel: backup?.model ?? null })
    onDone(backup ? `${backup.model} is now the backup` : 'This job has no backup now')
  }

  return (
    <FormDialog title={`Backup for ${setup.useCase}`} button="Save backup" onSave={handleSave} onClose={onClose}>
      <ModelSelect label="Backup model" models={models} chosen={backup} emptyText="No backup" onChange={setBackup}
        helperText="Small models can break a job that must answer in JSON" />
    </FormDialog>
  )
}
