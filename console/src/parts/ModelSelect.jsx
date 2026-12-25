import { MenuItem, TextField } from '@mui/material'
import { providerName } from '../format'

const toValue = (choice) => (choice ? `${choice.provider}|${choice.model}` : '')

export default function ModelSelect({ label, models, chosen, onChange, emptyText, helperText }) {
  return (
    <TextField select fullWidth margin="dense" label={label} required={!emptyText} value={toValue(chosen)} helperText={helperText}
      slotProps={{ select: { displayEmpty: Boolean(emptyText) }, inputLabel: { shrink: true } }}
      onChange={(event) => onChange(models.find((one) => toValue(one) === event.target.value) ?? null)}>
      {emptyText && <MenuItem value="">{emptyText}</MenuItem>}
      {models.map((one) => <MenuItem key={toValue(one)} value={toValue(one)}>{providerName(one.provider)}, {one.model}</MenuItem>)}
    </TextField>
  )
}
