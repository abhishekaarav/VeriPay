import { useEffect, useState } from 'react'
import { Outlet, useLocation } from 'react-router-dom'
import { useWallet } from '@/hooks/useWallet'
import FloatingChatbotWidget from '@/components/chatbot/FloatingChatbotWidget'
import Navbar from './Navbar'
import Sidebar from './Sidebar'
import WalletDialogs from './WalletDialogs'

export default function WalletLayout() {
  const { load, history, hide } = useWallet()
  const [menu, setMenu] = useState(false)
  const { pathname } = useLocation()
  const inFlight = history.some(row => ['PENDING','PROCESSING'].includes(row.status))
  useEffect(() => {
    load()
    const poll = setInterval(() => {
      if (!document.hidden) load('history','notices','balance','requests')
    }, 30000)
    return () => clearInterval(poll)
  }, [])
  useEffect(() => {
    if (!inFlight) return
    const poll = setInterval(() => load('history','balance','notices'), 5000)
    return () => clearInterval(poll)
  }, [inFlight])
  useEffect(() => {
    hide()
    setMenu(false)
    window.scrollTo(0,0)
  }, [pathname])
  return <div className="workspace" onKeyDown={e => { if (e.key === 'Escape') setMenu(false) }}>
    <Sidebar visible={menu} collapse={() => setMenu(false)}/>
    <Navbar expand={() => setMenu(true)}/>
    <main className="content"><Outlet/></main>
    <WalletDialogs/>
    <FloatingChatbotWidget/>
  </div>
}
