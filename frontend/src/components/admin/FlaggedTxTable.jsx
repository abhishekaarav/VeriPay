import { useCallback, useState } from 'react'
import { ShieldCheck } from 'lucide-react'
import { useSelector } from 'react-redux'
import { useTask, useResource } from '@/hooks/useTask'
import { useWallet } from '@/hooks/useWallet'
import { transactionService as tx } from '@/services/transactionService'
import Loader, { Empty, ErrorText } from '@/components/common/Loader'
import Badge from '@/components/common/Badge'
import Button from '@/components/common/Button'
import FraudExplainerPanel from '@/components/chatbot/FraudExplainerPanel'
import { money, date, shortId } from '@/utils/format'

export function FraudReview({ item }) {
  const { toast, hide } = useWallet()
  const { run, busy, error } = useTask()
  function submit(e) {
    e.preventDefault()
    const review = Object.fromEntries(new FormData(e.currentTarget))
    run(async () => {
      if (!review.reason.trim()) throw new Error('Provide a review reason.')
      await tx.reviewFraud(item.transactionId,review)
      hide()
      toast('Fraud review recorded')
    })
  }
  return <form className="stack" onSubmit={submit}>
    <div><strong>{money(item.amount)}</strong><p className="break-all text-xs text-muted">{item.transactionId}</p></div>
    <FraudExplainerPanel risk={item.risk}/>
    {item.review ? <><Badge status={item.review.verdict}/><p className="break-words">{item.review.reason}</p></> : <>
      <label>Decision<select name="verdict" defaultValue="" required>
        <option value="" disabled>Select decision</option><option value="CONFIRMED_FRAUD">Confirm fraud</option><option value="FALSE_POSITIVE">Clear alert</option>
      </select></label>
      <label>Reason<textarea required name="reason" rows={3} maxLength={500}/></label>
      <ErrorText>{error}</ErrorText><Button busy={busy} type="submit">Submit decision</Button>
    </>}
  </form>
}

export default function FlaggedTxTable() {
  const { show } = useWallet()
  const [disputes, setDisputes] = useState(false)
  const [page, setPage] = useState(0)
  const popup = useSelector(s => s.ui.popup?.type)
  const loader = useCallback(() => disputes ? tx.reviewQueue() : tx.flagged(page),[disputes,page,popup])
  const { data, error, reload } = useResource(loader)
  return <section className="panel space-y-5">
    <div className="flex flex-wrap gap-2">
      <Button variant={disputes ? 'outline' : 'primary'} onClick={() => setDisputes(false)}>Risk cases</Button>
      <Button variant={disputes ? 'primary' : 'outline'} onClick={() => setDisputes(true)}>Open disputes</Button>
    </div>
    {error ? <ErrorText retry={reload}>{error}</ErrorText> : !data ? <Loader/> : !data.length ?
      <Empty icon={ShieldCheck} title="No cases in this queue"/> :
      <div className="divide-y">{data.map(item => item.transferId ?
        <div key={item.id} className="item-row">
          <div><strong>Dispute · {shortId(item.transferId)}</strong><p className="max-w-md break-words text-muted">{item.reason}</p></div>
          <Button variant="soft" onClick={() => show('review',{ ticket:item })}>Review dispute</Button>
        </div> :
        <div key={item.transactionId} className="item-row">
          <div><strong>{money(item.amount)} · {item.risk.score}/100</strong><p className="text-muted">{date(item.occurredAt)} · {shortId(item.transactionId)}</p></div>
          <Badge status={item.review?.verdict || item.risk.decision}/>
          <Button variant="soft" onClick={() => show('fraud',{ item })}>Explain & review</Button>
        </div>)}</div>}
    {!disputes && <div className="row">
      <button className="link" disabled={!page} onClick={() => setPage(page-1)}>Previous</button>
      Page {page+1}<button className="link" disabled={data?.length !== 25} onClick={() => setPage(page+1)}>Next</button>
    </div>}
  </section>
}
