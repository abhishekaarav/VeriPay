import { Search, SlidersHorizontal } from 'lucide-react'
import { useSearchParams } from 'react-router-dom'
import { ORDERS, CATEGORIES } from '@/constants'
import { txName, person } from '@/utils/format'
import { useWallet } from '@/hooks/useWallet'
import TransactionTable from './TransactionTable'

export default function FilterBar() {
  const [params, update] = useSearchParams()
  const { history, user } = useWallet()
  function select(key, value) {
    const copy = new URLSearchParams(params)
    if (value) copy.set(key, value)
    else copy.delete(key)
    update(copy, { replace: true })
  }
  const q = params.get('q') || ''
  const filtered = history.filter(tx => [txName(tx,user.id),tx.id,person(tx,user.id),tx.category].join(' ').toLowerCase().includes(q.toLowerCase())
    && (!params.has('category') || params.get('category') === tx.category)
    && (!params.has('status') || params.get('status') === tx.status)
    && (!params.has('direction') || params.get('direction') === (tx.sender === user.id ? 'Sent' : 'Received')))
  return <>
    <div className="filters">
      <div className="relative"><Search className="absolute left-3 top-3.5 text-muted" size={17}/>
        <input aria-label="Search" placeholder="Search by name or ID" className="!pl-10" value={q} onChange={e => select('q',e.target.value)}/>
      </div>
      <select aria-label="Category" value={params.get('category') || ''} onChange={e => select('category',e.target.value)}>
        <option value="">All categories</option>{CATEGORIES.map(c => <option key={c} value={c.toUpperCase()}>{c}</option>)}
      </select>
      <select aria-label="Status" value={params.get('status') || ''} onChange={e => select('status',e.target.value)}>
        <option value="">All statuses</option>{Object.entries(ORDERS).map(([k,label]) => <option key={k} value={k}>{label}</option>)}
      </select>
      <select aria-label="Direction" value={params.get('direction') || ''} onChange={e => select('direction',e.target.value)}>
        <option value="">All flows</option><option>Sent</option><option>Received</option>
      </select>
      <button className="link" onClick={() => update({})}><SlidersHorizontal size={16}/>Reset</button>
    </div>
    <TransactionTable rows={filtered}/>
  </>
}
