import { NavLink, Link } from 'react-router-dom'
import { LayoutDashboard, ArrowRightLeft, ChartNoAxesCombined, ReceiptText, CalendarClock, MessagesSquare,
  ShieldAlert, HandCoins, UsersRound, LogIn, LogOut, Settings2, X, CircleHelp, ShieldCheck } from 'lucide-react'
import { useWallet } from '@/hooks/useWallet'
import Brand from '@/components/common/Brand'

const primary = [
  ['/', 'Dashboard', LayoutDashboard],
  ['/payments', 'Payments', ArrowRightLeft],
  ['/transactions', 'Transactions', ReceiptText],
  ['/analytics', 'Analytics', ChartNoAxesCombined],
]
const tools = [
  ['/requests', 'Requests', HandCoins], ['/split', 'Split bills', UsersRound],
  ['/autopay', 'AutoPay', CalendarClock], ['/disputes', 'Disputes', MessagesSquare],
]

export default function Sidebar({ visible, collapse }) {
  const { requests, user, show, enter } = useWallet()
  const count = requests.filter(item => item.payer === user.id && item.status === 'PENDING').length
  const group = (list, name) => <section>
    <div className="nav-section">{name}</div>
    {list.map(([to,label,Icon]) => <NavLink end key={to} onClick={collapse} to={to} className="nav-item">
      <Icon size={20}/>{label}{to === '/requests' && count > 0 && <span className="nav-count">{count}</span>}
    </NavLink>)}
  </section>
  return <>
    {visible && <button className="fixed inset-0 z-30 bg-slate-950/40 lg:hidden" aria-label="Close navigation" onClick={collapse}/>}
    <aside className={'sidebar ' + (visible ? 'visible' : '')}>
      <div className="row px-3">
        <Link to="/" onClick={collapse}><Brand/></Link>
        <button className="lg:hidden" onClick={collapse} aria-label="Close menu"><X/></button>
      </div>
      <nav className="grow space-y-8">
        {group(primary, 'Menu')}
        {group(tools, 'Manage')}
        {user.role === 'ROLE_ADMIN' && group([['/admin', 'Risk review', ShieldAlert]], 'Administration')}
      </nav>
      <div>
        <button className="nav-item" onClick={() => { collapse(); show('settings') }}><Settings2 size={20}/>Settings</button>
        <button className="nav-item" onClick={() => { collapse(); show('help') }}><CircleHelp size={20}/>Help & support</button>
        <div className="mt-4 border-t pt-4">
          {user.demo ? <Link className="nav-item text-brand" onClick={collapse} to="/login"><LogIn size={20}/>Sign in</Link>
            : <button className="nav-item" onClick={() => enter(null,false,'/login')}><LogOut size={20}/>Sign out</button>}
        </div>
      </div>
    </aside>
  </>
}

export function SecurityDetails() {
  const { user, profile, navigate, hide } = useWallet()
  return <div className="stack">
    <div className="surface-inset flex items-start gap-3"><ShieldCheck className="shrink-0 text-brand"/>
      <div><strong>Payment security</strong><p className="mt-1 text-muted">Confirm transfers with your four-digit MPIN. Never share your MPIN or OTP.</p></div>
    </div>
    <button className="btn btn-primary" onClick={() => { hide(); navigate('/setup') }}>{profile?.mpinSet ? 'Reset' : 'Set up'} MPIN</button>
    {user.demo && <p className="text-muted">This local demo uses sample funds and transactions. Sign in for your own wallet.</p>}
  </div>
}
