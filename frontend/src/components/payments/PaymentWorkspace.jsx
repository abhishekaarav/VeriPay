import { useCallback } from 'react'
import { useSelector } from 'react-redux'
import { CalendarClock, HandCoins, UsersRound, Plus, QrCode, ScanLine, Send } from 'lucide-react'
import { useWallet } from '@/hooks/useWallet'
import { useResource, useTask } from '@/hooks/useTask'
import { transactionService as tx } from '@/services/transactionService'
import Button from '@/components/common/Button'
import Badge from '@/components/common/Badge'
import { date, time, title, shortId, money } from '@/utils/format'
import Loader, { Empty, ErrorText } from '@/components/common/Loader'
import BillSplitCard from './BillSplitCard'

async function groups() {
  const list = await tx.splits()
  const byGroup = new Map()
  for (const share of list) {
    if (!byGroup.has(share.groupId)) byGroup.set(share.groupId, [])
    byGroup.get(share.groupId).push(share)
  }
  return Array.from(byGroup.values())
}

const config = {
  requests: [tx.requests,'Money requests','Request money','request',HandCoins],
  split: [groups,'Group expenses','Split a bill','split',UsersRound],
  autopay: [tx.schedules,'Payment reminders','Schedule payment','autopay',CalendarClock],
}

export function PaymentList({ type }) {
  const { user, show, toast, load } = useWallet()
  const [fetchRows, heading, label, modal, Icon] = config[type]
  const popup = useSelector(s => s.ui.popup?.type)
  const loader = useCallback(() => fetchRows(),[fetchRows,popup])
  const { data, error, reload } = useResource(loader)
  const action = useTask()
  const execute = (method, id, msg) => action.run(async () => {
    await method(id)
    await reload()
    load('requests','notices')
    toast(msg)
  })
  return <div className="stack">
    <header className="row flex-wrap gap-3">
      <h1>{heading}</h1><Button onClick={() => show(modal)}><Plus size={17}/>{label}</Button>
    </header>
    <ErrorText>{action.error}</ErrorText>
    {error ? <ErrorText retry={reload}>{error}</ErrorText> : !data ? <Loader/> :
      !data.length ? <div className="panel"><Empty title={'No ' + heading.toLowerCase() + ' yet'} icon={Icon}><p>Use the button above to get started.</p></Empty></div> :
      type === 'split' ? data.map(shares => <BillSplitCard key={shares[0].groupId} shares={shares}/>) :
      <div className="panel divide-y">
        {data.map(row => type === 'autopay' ?
          <div key={row.id} className="item-row">
            <div><strong>{money(row.amount)} · {title(row.frequency)}</strong>
              <p className="text-muted">{shortId(row.recipient)} · {date(row.nextRun)} at {time(row.nextRun)}</p>
            </div>
            {row.active ? <Button variant="outline" disabled={action.busy} onClick={() => execute(tx.cancel,row.id,'Reminder cancelled')}>Cancel</Button> : <Badge status="INACTIVE"/>}
          </div> :
          <div key={row.id} className="item-row">
            <div className="min-w-0"><strong className="break-words">{row.description} · {money(row.amount)}</strong>
              <p className="text-muted">{row.payer === user.id ? 'Requested by ' + shortId(row.payee) : 'Requested from ' + shortId(row.payer)}</p>
            </div>
            {row.payer === user.id && row.status === 'PENDING' ? <div className="flex gap-2">
              <Button variant="outline" disabled={action.busy} onClick={() => execute(tx.decline,row.id,'Request declined')}>Decline</Button>
              <Button onClick={() => show('send',{share:row})}>Accept & pay</Button>
            </div> : <Badge status={row.status}/>}
          </div>)}
      </div>}
  </div>
}

export default function PaymentWorkspace() {
  const { show, navigate } = useWallet()
  return <div className="space-y-8">
    <div className="grid grid-cols-2 gap-4 md:grid-cols-3">
      {[[Send,'Send money','send','purple'],[ScanLine,'Scan & pay','scan','blue'],[HandCoins,'Request money','request','green'],
        [UsersRound,'Split bills','/split','orange'],[CalendarClock,'AutoPay','/autopay','purple'],[QrCode,'My QR','myQR','green']].map(([Icon,label,action,color]) =>
        <button key={label} className="panel grid justify-items-center gap-3 font-semibold hover:border-brand"
          onClick={() => action.startsWith('/') ? navigate(action) : show(action)}><span className={'tint ' + color}><Icon/></span>{label}</button>)}
    </div>
    <PaymentList type="requests"/>
  </div>
}
