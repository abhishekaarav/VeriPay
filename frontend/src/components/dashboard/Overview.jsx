import { CalendarDays } from 'lucide-react'
import { useWallet } from '@/hooks/useWallet'
import QuickActions from './QuickActions'
import BalanceCard from './BalanceCard'
import TransactionTable from '@/components/transactions/TransactionTable'
import SpendingLineChart from '@/components/analytics/SpendingLineChart'
import { ErrorText } from '@/components/common/Loader'

export default function Overview() {
  const { profile, history, load, problems } = useWallet()
  const today = new Date().toLocaleDateString('en-GB', { weekday:'long', day:'numeric', month:'long', year:'numeric' })
  return <div className="overview">
    <div className="row flex-wrap gap-2">
      <h1 className="break-all">Welcome back{profile && ', ' + profile.name.split(' ')[0]} <span className="wave">👋</span></h1>
      <span className="flex items-center gap-2 text-[13px] font-medium text-muted"><CalendarDays size={16}/>{today}</span>
    </div>
    <ErrorText retry={() => load('profile')}>{problems.profile}</ErrorText>
    <div className="wallet-grid"><BalanceCard/><QuickActions/></div>
    <div className="activity-grid">
      <TransactionTable rows={history.slice(0,5)} recent/>
      <SpendingLineChart/>
    </div>
  </div>
}
