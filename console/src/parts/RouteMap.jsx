import { Box, Typography, useMediaQuery } from '@mui/material'
import { useTheme } from '@mui/material/styles'
import { providerName } from '../format'

// Shows where the calls of one app go right now. The gap in the middle is the circuit breaker
export default function RouteMap({ appName, routes }) {
  const theme = useTheme()
  const isPhone = useMediaQuery(theme.breakpoints.down('sm'))
  if (routes.length === 0) return <Typography>This app has no AI jobs yet.</Typography>

  const route = routes.find((one) => one.state !== 'CLOSED') ?? routes.find((one) => one.backupProvider) ?? routes[0]
  const main = providerName(route.provider)
  const withBackup = routes.find((one) => one.provider === route.provider && one.backupProvider)
  const backup = withBackup ? providerName(withBackup.backupProvider) : null
  const onBackup = route.state === 'OPEN' && backup
  const colors = theme.vars.palette
  const mainColor = route.state === 'OPEN' ? colors.route.track : colors.route.main
  const backupColor = onBackup || (route.state === 'HALF_OPEN' && backup) ? colors.route.backup : colors.route.track

  const p = isPhone
    ? { width: 340, height: 222, nexus: 96, y: 62, contact: 150, lever: 204, end: 238, backupY: 190, appX: 0, showAppBox: false }
    : { width: 820, height: 192, nexus: 330, y: 70, contact: 430, lever: 520, end: 640, backupY: 160, appX: 150, showAppBox: true }
  const leverEnd = { CLOSED: [p.lever, p.y], UNKNOWN: [p.lever, p.y], HALF_OPEN: [p.lever - 8, p.y - 20], OPEN: [p.lever - 22, p.y - 38] }[route.state]

  return (
    <Box>
      <Typography sx={{ mb: 1, fontSize: '1.05rem' }}>{sentence(route.state, main, backup)}</Typography>
      <Box component="svg" viewBox={`0 0 ${p.width} ${p.height}`} role="img" aria-label={sentence(route.state, main, backup)}
        sx={{
          width: '100%', maxWidth: isPhone ? p.width : 1000, display: 'block', fontFamily: 'inherit',
          '& text': { fill: colors.text.primary }, '& .quiet': { fill: colors.text.secondary },
          '& .moving': { strokeDasharray: '2 14', animation: 'move 1.1s linear infinite' },
          '@keyframes move': { to: { strokeDashoffset: -16 } },
          '@media (prefers-reduced-motion: reduce)': { '& .moving': { animation: 'none' } },
        }}>
        {/* app to Nexus */}
        <Track d={`M${p.appX} ${p.y} H${p.nexus}`} color={colors.route.main} moving />
        {/* Nexus to the main AI, through the switch */}
        <Track d={`M${p.nexus} ${p.y} H${p.contact}`} color={mainColor} moving={route.state !== 'OPEN'} />
        <Track d={`M${p.lever} ${p.y} H${p.end}`} color={mainColor} moving={route.state !== 'OPEN'} />
        {/* Nexus to the backup */}
        {backup && <Track d={`M${p.nexus} ${p.y} V${p.backupY - 24} Q${p.nexus} ${p.backupY} ${p.nexus + 24} ${p.backupY} H${p.end}`}
          color={backupColor} moving={backupColor === colors.route.backup} />}

        <path d={`M${p.contact} ${p.y} L${leverEnd[0]} ${leverEnd[1]}`} stroke={colors.text.primary} strokeWidth="5" strokeLinecap="round" />
        <circle cx={p.contact} cy={p.y} r="7" fill={colors.background.paper} stroke={colors.text.primary} strokeWidth="3" />
        <circle cx={p.lever} cy={p.y} r="7" fill={colors.background.paper} stroke={colors.text.primary} strokeWidth="3" />
        <text className="quiet" x={(p.contact + p.lever) / 2} y={p.y + 32} textAnchor="middle" fontSize="13">{isPhone ? switchWord[route.state].split(',')[0] : switchWord[route.state]}</text>

        {p.showAppBox && <Station x={0} y={p.y} width={150} title={appName} text="your app" colors={colors} />}
        <circle cx={p.nexus} cy={p.y} r="26" fill="#3a1d3f" />
        <circle cx={p.nexus} cy={p.y} r="8" fill="#f08bb4" />
        <text x={p.nexus} y={p.y - 38} textAnchor="middle" fontSize="15" fontWeight="650">Nexus</text>
        <Station x={p.end} y={p.y} width={isPhone ? 100 : 178} title={main} text={isPhone ? 'main' : route.model} colors={colors} dot={mainColor} />
        {backup && <Station x={p.end} y={p.backupY} width={isPhone ? 100 : 178} title={backup}
          text={isPhone ? 'backup' : withBackup.backupModel} colors={colors} dot={backupColor} />}
      </Box>
    </Box>
  )
}

const switchWord = { CLOSED: 'closed, calls go through', OPEN: 'open, no calls', HALF_OPEN: 'one call checks', UNKNOWN: 'not known' }

function sentence(state, main, backup) {
  if (state === 'OPEN') {
    return backup ? `${main} is down. ${backup} answers in its place.` : `${main} is down, and there is no backup. Calls get an error.`
  }
  if (state === 'HALF_OPEN') return `${main} was down. The next call checks whether it is back.`
  if (state === 'UNKNOWN') return `Redis does not answer, so Nexus cannot tell whether ${main} is down.`
  return backup ? `${main} is answering. ${backup} is ready as the backup.` : `${main} is answering. There is no backup.`
}

function Track({ d, color, moving = false }) {
  return (
    <>
      <path d={d} fill="none" stroke={color} strokeWidth="6" strokeLinecap="round" />
      {moving && <path className="moving" d={d} fill="none" stroke="#fff" strokeOpacity="0.85" strokeWidth="3" strokeLinecap="round" />}
    </>
  )
}

function Station({ x, y, width, title, text, colors, dot }) {
  return (
    <g>
      <rect x={x + 1} y={y - 27} width={width - 2} height="54" rx="6" fill={colors.background.paper} stroke={colors.text.primary} strokeWidth="1.5" />
      <text x={x + 14} y={y - 3} fontSize="15" fontWeight="650">{title}</text>
      <text className="quiet" x={x + 14} y={y + 16} fontSize="12.5">{text}</text>
      {dot && <circle cx={x + width - 16} cy={y - 8} r="5" fill={dot} />}
    </g>
  )
}
