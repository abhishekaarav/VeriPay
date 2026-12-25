import { useSelector, useDispatch } from 'react-redux'
import { Menu, Moon, Sun, ChevronDown, Search } from 'lucide-react'
import { useLocation } from 'react-router-dom'
import { useWallet } from '@/hooks/useWallet'
import { toggleTheme } from '@/store/uiSlice'
import Avatar from '@/components/common/Avatar'
import NotificationBell from './NotificationBell'
import Brand from '@/components/common/Brand'

const titles = {
  '/payments': 'Payments', '/transactions': 'Transactions', '/analytics': 'Analytics',
  '/requests': 'Requests', '/split': 'Split bills', '/autopay': 'AutoPay', '/disputes': 'Disputes',
  '/admin': 'Risk review',
}

export function ThemeButton() {
  const dark = useSelector(state => state.ui.theme === 'dark')
  const dispatch = useDispatch()
  return <button className="icon-btn head-btn" aria-label={dark ? 'Light mode' : 'Dark mode'}
    onClick={() => dispatch(toggleTheme())}>{dark ? <Sun size={20}/> : <Moon size={20}/>}</button>
}

export default function Navbar({ expand }) {
  const { profile, user, show } = useWallet()
  const { pathname } = useLocation()
  const name = profile?.name || 'My account'
  return <header className="topbar">
    <div className="flex items-center gap-3">
      <button className="icon-btn lg:hidden" aria-label="Open menu" onClick={expand}><Menu size={23}/></button>
      <span className="hidden text-[19px] font-bold tracking-tight lg:block">{titles[pathname] || 'Dashboard'}</span>
      <div className="flex lg:hidden"><Brand/></div>
    </div>
    <div className="flex items-center gap-1 sm:gap-3">
      <button className="head-btn icon-btn hidden sm:flex" aria-label="Search transactions" onClick={() => show('search')}><Search size={20}/></button>
      <ThemeButton/>
      <NotificationBell/>
      <div className="mx-2 hidden h-8 border-l sm:block"/>
      <button className="flex items-center gap-3 text-left" aria-label="Account menu" onClick={() => show('account')}>
        <Avatar size={39} name={name} index={user.demo ? 6 : -1} />
        <div className="hidden sm:block">
          <p className="max-w-40 truncate text-sm font-bold">{name}</p>
          <p className="text-xs text-muted">{user.demo ? 'Demo account' : user.role === 'ROLE_ADMIN' ? 'Administrator' : 'Personal account'}</p>
        </div>
        <ChevronDown className="hidden text-muted sm:block" size={16}/>
      </button>
    </div>
  </header>
}
