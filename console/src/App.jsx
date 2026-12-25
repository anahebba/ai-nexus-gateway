import { useQuery } from '@tanstack/react-query'
import { whoAmI } from './api/consoleApi'
import HomePage from './HomePage'
import LoginPage from './LoginPage'

export default function App() {
  const { data: person, isPending, isError } = useQuery({ queryKey: ['me'], queryFn: whoAmI })

  if (isPending) return <p>Loading...</p>
  if (isError) return <p>Nexus does not answer. Is it running?</p>
  if (!person) return <LoginPage />
  return <HomePage person={person} />
}