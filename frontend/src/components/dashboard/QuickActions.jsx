import { ArrowUpRight, ArrowDownLeft, ScanLine, UsersRound, Plus } from 'lucide-react'
import { PEOPLE } from '@/constants'
import { useWallet } from '@/hooks/useWallet'
import Avatar from '@/components/common/Avatar'

const actions = [
  [ArrowUpRight, 'Send money', 'purple', 'send'],
  [ArrowDownLeft, 'Request', 'green', 'request'],
  [ScanLine, 'Scan & pay', 'blue', 'scan'],
  [UsersRound, 'Split bill', 'orange', 'split'],
]

export default function QuickActions() {
  const { show, user } = useWallet()
  const known = JSON.parse(localStorage.getItem('payees:' + user.id) || '[]')
  const people = user.demo ? PEOPLE.slice(0,5) : known.slice(0,5)
  return <section className="panel quick">
    <h2>Quick actions</h2>
    <div className="actions">
      {actions.map(([Icon, label, color, type]) => <button key={type} onClick={() => show(type)}>
        <span className={'tint ' + color}><Icon size={24} strokeWidth={2.2}/></span>{label}
      </button>)}
    </div>
    <div className="flex min-w-0 items-center gap-4 border-t pt-4 sm:gap-6">
      <span className="shrink-0 font-semibold">Send again</span>
      <div className="flex flex-1 items-center justify-between gap-2 overflow-x-auto py-1">
        {people.map(p => <button key={p.vpa} className="contact" title={p.vpa} aria-label={'Send to ' + p.name}
          onClick={() => show('send',{ vpa: p.vpa })}>
          <Avatar index={p.index ?? -1} name={p.name} size={39}/>
        </button>)}
        <button className="new-contact" aria-label="New recipient" onClick={() => show('send')}><Plus size={19}/></button>
        {!people.length && <button onClick={() => show('send')} className="mr-auto text-sm text-muted">New recipient</button>}
      </div>
    </div>
  </section>
}
