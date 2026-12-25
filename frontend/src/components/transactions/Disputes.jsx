import { useCallback } from 'react'
import { useSelector } from 'react-redux'
import { ShieldCheck } from 'lucide-react'
import { transactionService } from '@/services/transactionService'
import { useResource } from '@/hooks/useTask'
import { useWallet } from '@/hooks/useWallet'
import { canDispute, money, shortId } from '@/utils/format'
import Loader, { Empty, ErrorText } from '@/components/common/Loader'
import Button from '@/components/common/Button'
import Badge from '@/components/common/Badge'

export default function Disputes() {
  const { history, user, show } = useWallet()
  const popup = useSelector(s => s.ui.popup?.type)
  const { data, error, reload } = useResource(useCallback(() => transactionService.disputes(), [popup]))
  if (error) return <ErrorText retry={reload}>{error}</ErrorText>
  if (!data) return <Loader/>
  const eligible = history.filter(t => canDispute(t,user.id) && !data.some(d => d.transferId === t.id))
  return <div className="space-y-5">
    <section className="panel">
      <h2>My disputes</h2>
      {data.map(d => <div className="item-row" key={d.id}>
        <div className="min-w-0"><strong>{shortId(d.transferId)}</strong><p className="break-words text-muted">{d.reason}</p></div><Badge status={d.status}/>
      </div>)}
      {!data.length && <Empty icon={ShieldCheck} title="No disputes raised"/>}
    </section>
    <section className="panel">
      <h2>Eligible payments</h2>
      <p className="my-2 text-sm text-muted">You can dispute a failed, blocked or flagged outgoing transfer once.</p>
      {eligible.map(tx => <div className="item-row" key={tx.id}>
        <strong>{shortId(tx.recipient)} · {money(tx.amount)}</strong><Badge status={tx.status}/>
        <Button variant="soft" onClick={() => show('dispute',{tx})}>Raise dispute</Button>
      </div>)}
    </section>
  </div>
}
