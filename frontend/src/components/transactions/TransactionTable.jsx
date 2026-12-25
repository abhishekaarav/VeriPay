import { useState } from 'react'
import { ArrowDownLeft, ArrowUpRight, ArrowRight, ChevronRight, History, Sparkles, ShieldQuestion } from 'lucide-react'
import { PEOPLE } from '@/constants'
import { Link } from 'react-router-dom'
import { useWallet } from '@/hooks/useWallet'
import { canDispute, date, time, localDay, money, person, title, txName } from '@/utils/format'
import { Empty, ErrorText } from '@/components/common/Loader'
import Button from '@/components/common/Button'
import Badge from '@/components/common/Badge'
import Avatar from '@/components/common/Avatar'
import PdfReceiptButton from '@/components/receipt/PdfReceiptButton'
import FraudExplainerPanel from '@/components/chatbot/FraudExplainerPanel'

function Merchant({ tx, user }) {
  if (tx.name === 'Swiggy') return <span className="merchant bg-[#ff7026]">
    <svg width="26" height="30" viewBox="0 0 32 36" aria-hidden="true">
      <path fill="white" d="M29 14H15v-4h5V7h-9v10h17q-3 8-12 17Q2 23 2 14a14 14 0 0 1 27 0"/>
      <path fill="#ff7026" d="M9 19h12v3h-6v4z"/>
    </svg></span>
  if (tx.name === 'Amazon') return <span className="merchant bg-[#202934] text-white">
    <svg width="28" height="29" viewBox="0 0 32 32" aria-hidden="true">
      <text x="7" y="21" fill="white" fontSize="30" fontWeight="bold" fontFamily="Arial">a</text>
      <path d="M3 24Q16 33 28 23M24 23L29 22L28 26" stroke="#ffae34" strokeWidth="2" fill="none" strokeLinecap="round"/>
    </svg></span>
  if (tx.name === 'Netflix') return <span className="merchant bg-[#141318]"><svg height="24" width="17" viewBox="0 0 17 24" fill="#c70816" aria-hidden="true">
    <path d="M1 0H6V23L1 24ZM11 0H16V24L11 23Z"/><path d="M1 0H6L16 24L11 23Z" fill="#ff1326"/></svg></span>
  const known = PEOPLE.find(p => p.vpa === person(tx, user))
  if (known) return <Avatar index={known.index}/>
  return tx.sender === user ? <span className="merchant purple"><ArrowUpRight size={22}/></span>
    : <span className="merchant green"><ArrowDownLeft size={22}/></span>
}

function when(value) {
  const today = new Date(), yesterday = new Date()
  yesterday.setDate(today.getDate()-1)
  const day = localDay(new Date(value))
  const dayLabel = day === localDay(today) ? 'Today' : day === localDay(yesterday) ? 'Yesterday' : date(value)
  return dayLabel + ', ' + time(value)
}

export default function TransactionTable({ rows, recent = false }) {
  const { user, show, load, problems } = useWallet()
  return <section className="panel tx-panel">
    <div className="row mb-2"><h2>{recent ? 'Recent transactions' : 'Transactions'}</h2>
      {recent ? <Link to="/transactions" className="link">View all <ArrowRight size={15}/></Link>
        : <span className="text-muted">{rows.length} results</span>}</div>
    {problems.history && <ErrorText retry={() => load('history')}>{problems.history}</ErrorText>}
    {!rows.length && !problems.history && <Empty title={recent ? 'No transactions yet' : 'No matching transactions'} icon={History}/>}
    <div className="divide-y">
      {rows.map(tx => {
        const outgoing = tx.sender === user.id
        const settled = tx.status === 'SUCCEEDED'
        return <button className="transaction-row" key={tx.id} onClick={() => show('transaction', { tx })}>
          <Merchant tx={tx} user={user.id}/>
          <div className="min-w-0 flex-1 text-left">
            <div className="truncate font-semibold">{txName(tx,user.id)}</div>
            <div className="mt-1 truncate text-[12px] text-muted">{when(tx.createdAt)}</div>
          </div>
          <span className="tx-category">{title(tx.category)}</span>
          <div className="tx-value">
            <div className={'font-bold tabular-nums ' + (!outgoing && settled ? 'positive' : '')}>
              {settled ? outgoing ? '−' : '+' : ''}{money(tx.amount)}
            </div>
            {!settled && <Badge status={tx.status}/>}
          </div>
          <ChevronRight className="tx-end text-muted" size={16}/>
        </button>
      })}
    </div>
  </section>
}

export function TransactionDetail({ tx: initial }) {
  const { history, user, show } = useWallet()
  const tx = history.find(t => t.id === initial.id) || initial
  const [explain, setExplain] = useState(false)
  return <div className="stack">
    <div className="flex flex-col items-center gap-2 text-center">
      <Merchant tx={tx} user={user.id}/>
      <h2>{txName(tx,user.id)}</h2>
      <div className="text-3xl font-bold">{money(tx.amount)}</div><Badge status={tx.status}/>
    </div>
    <dl className="details">
      {Object.entries({ Date: date(tx.createdAt) + ' · ' + time(tx.createdAt), Category: title(tx.category),
        From: tx.sender === user.id ? 'You' : tx.sender, To: tx.recipient === user.id ? 'You' : tx.recipient,
        'Transaction ID': tx.id, ...(tx.failure && { Reason: title(tx.failure) }) })
        .map(([key,value]) => <div key={key}><dt>{key}</dt><dd>{value}</dd></div>)}
    </dl>
    {user.id === tx.sender && ['FLAGGED','BLOCKED'].includes(tx.status) &&
      (explain ? <FraudExplainerPanel txId={tx.id}/> :
      <Button onClick={() => setExplain(true)}><Sparkles size={16}/>Explain with AI</Button>)}
    <PdfReceiptButton tx={tx}/>
    {canDispute(tx,user.id) && <Button variant="outline" onClick={() => show('dispute',{ tx })}><ShieldQuestion size={17}/>Raise dispute</Button>}
  </div>
}
