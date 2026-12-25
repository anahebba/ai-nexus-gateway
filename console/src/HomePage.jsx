import { useState } from 'react'
import { Alert, Box, Button, Drawer, Link, MenuItem, Select, Snackbar, Typography, useMediaQuery } from '@mui/material'
import { useColorScheme, useTheme } from '@mui/material/styles'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { forgetPerson, logOut, myApps } from './api/consoleApi'
import { errorText } from './format'
import ActivityPage from './pages/ActivityPage'
import AppsPage from './pages/AppsPage'
import BudgetPage from './pages/BudgetPage'
import CallsPage from './pages/CallsPage'
import OverviewPage from './pages/OverviewPage'
import PeoplePage from './pages/PeoplePage'
import PromptsPage from './pages/PromptsPage'
import SecurityPage from './pages/SecurityPage'
import NexusLogo from './parts/NexusLogo'
import { WaitFor } from './parts/Panel'
import PasswordDialog from './parts/PasswordDialog'
import { menuColors } from './theme'
import { address, usePage } from './usePage'

const appPages = { overview: ['Overview', OverviewPage], calls: ['Calls', CallsPage], prompts: ['Prompts', PromptsPage], budget: ['Budget', BudgetPage] }
const companyPages = { apps: ['Apps', AppsPage], people: ['People', PeoplePage], activity: ['Activity', ActivityPage], security: ['Security', SecurityPage] }

export default function HomePage({ person }) {
  const query = useQuery({ queryKey: ['apps'], queryFn: myApps })
  return <WaitFor query={query}>{(apps) => <Console person={person} apps={apps} />}</WaitFor>
}

function Console({ person, apps }) {
  const isPhone = useMediaQuery(useTheme().breakpoints.down('md'))
  const [isMenuOpen, setIsMenuOpen] = useState(false)
  const here = usePage()
  const appName = apps.includes(here.appName) ? here.appName : apps.find((app) => app === 'salary-app') ?? apps[0]
  const seesCompany = ['ADMIN', 'AUDITOR'].includes(person.role)
  const isCompanyPage = seesCompany && here.page in companyPages
  const page = isCompanyPage || here.page in appPages ? here.page : 'overview'
  const [, Page] = isCompanyPage ? companyPages[page] : appPages[page]
  const menu = <Menu person={person} apps={apps} appName={appName} page={page} seesCompany={seesCompany} onChoose={() => setIsMenuOpen(false)} />

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh', flexDirection: { xs: 'column', md: 'row' } }}>
      {isPhone ? (
        <>
          <Box component="header" sx={{ display: 'flex', justifyContent: 'space-between', p: 1.5, bgcolor: menuColors.background, color: menuColors.text }}>
            <NexusLogo /><Button color="inherit" onClick={() => setIsMenuOpen(true)}>Menu</Button>
          </Box>
          <Drawer open={isMenuOpen} onClose={() => setIsMenuOpen(false)}>{menu}</Drawer>
        </>
      ) : <Box sx={{ position: 'sticky', top: 0, height: '100vh', flexShrink: 0 }}>{menu}</Box>}

      <Box component="main" sx={{ flexGrow: 1, minWidth: 0, p: { xs: 2, sm: 4 }, maxWidth: 1240 }}>
        {!isCompanyPage && !appName
          ? <Alert severity="info">You have no apps yet. Please ask an admin to give you one.</Alert>
          : <Page key={`${page}-${appName}`} appName={appName} person={person} apps={apps} />}
      </Box>
    </Box>
  )
}

function Menu({ person, apps, appName, page, seesCompany, onChoose }) {
  return (
    <Box sx={{ width: 244, height: '100%', minHeight: '100%', overflowY: 'auto', display: 'flex', flexDirection: 'column', p: 2, bgcolor: menuColors.background, color: menuColors.text }}>
      <Box sx={{ px: 1, py: 1, mb: 2 }}><NexusLogo /></Box>
      {apps.length > 0 && (
        <Select value={appName} size="small" fullWidth inputProps={{ 'aria-label': 'App' }}
          onChange={(event) => { window.location.hash = address(page in appPages ? page : 'overview', event.target.value); onChoose() }}
          sx={{ mb: 1.5, color: 'inherit', fontWeight: 650, '& fieldset': { borderColor: menuColors.quiet }, '& svg': { color: 'inherit' } }}>
          {apps.map((app) => <MenuItem key={app} value={app}>{app}</MenuItem>)}
        </Select>
      )}
      <Box component="nav" aria-label="Pages">
        {apps.length > 0 && Object.entries(appPages).map(([key, [name]]) => <MenuLink key={key} href={address(key, appName)} name={name} chosen={page === key} onClick={onChoose} />)}
        {seesCompany && (
          <Box sx={{ mt: 2, pt: 2, borderTop: `1px solid ${menuColors.chosen}` }}>
            {Object.entries(companyPages).map(([key, [name]]) => <MenuLink key={key} href={address(key)} name={name} chosen={page === key} onClick={onChoose} />)}
          </Box>
        )}
      </Box>
      <Box sx={{ flexGrow: 1, minHeight: 24 }} />
      <AboutMe person={person} />
    </Box>
  )
}

function MenuLink({ href, name, chosen, onClick }) {
  return (
    <Link href={href} onClick={onClick} underline="none" aria-current={chosen ? 'page' : undefined}
      sx={{
        display: 'block', px: 1.5, py: 1, my: 0.25, borderRadius: 1, color: chosen ? menuColors.text : menuColors.quiet, fontWeight: chosen ? 650 : 500,
        bgcolor: chosen ? menuColors.chosen : 'transparent', '&:hover': { color: menuColors.text }, '&:focus-visible': { outline: `2px solid ${menuColors.text}` },
      }}>{name}</Link>
  )
}

function AboutMe({ person }) {
  const { mode, setMode } = useColorScheme()
  const [isChangingPassword, setIsChangingPassword] = useState(false)
  const [message, setMessage] = useState('')
  const queryClient = useQueryClient()
  const button = { color: menuColors.quiet, justifyContent: 'flex-start', px: 1.5, '&:hover': { color: menuColors.text } }

  async function handleLogOut() {
    try {
      await logOut()
      forgetPerson(queryClient)
    } catch (error) {
      setMessage(`You are still logged in. ${errorText(error)}`)
    }
  }

  return (
    <Box sx={{ display: 'flex', flexDirection: 'column' }}>
      <Typography variant="body2" sx={{ px: 1.5, overflowWrap: 'anywhere' }}>{person.email}</Typography>
      <Typography variant="body2" sx={{ px: 1.5, mb: 1, color: menuColors.quiet }}>{person.role[0] + person.role.slice(1).toLowerCase()}</Typography>
      <Select value={mode ?? 'system'} size="small" variant="standard" disableUnderline inputProps={{ 'aria-label': 'Colors' }} onChange={(event) => setMode(event.target.value)}
        sx={{ px: 1.5, color: menuColors.quiet, fontSize: 14, fontWeight: 600, '& svg': { color: 'inherit' } }}>
        <MenuItem value="system">Colors like my computer</MenuItem>
        <MenuItem value="light">Light colors</MenuItem>
        <MenuItem value="dark">Dark colors</MenuItem>
      </Select>
      <Button sx={button} onClick={() => setIsChangingPassword(true)}>Change password</Button>
      <Button sx={button} onClick={handleLogOut}>Log out</Button>
      {isChangingPassword && <PasswordDialog onClose={() => setIsChangingPassword(false)}
        onChanged={() => { setIsChangingPassword(false); setMessage('Your password is changed') }} />}
      <Snackbar anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }} open={message !== ''} autoHideDuration={4000} onClose={() => setMessage('')} message={message} />
    </Box>
  )
}
