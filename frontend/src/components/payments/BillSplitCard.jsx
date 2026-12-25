import { useState } from 'react'
import { Plus, X } from 'lucide-react'
import { transactionService as tx } from '@/services/transactionService'
import { useWallet } from '@/hooks/useWallet'
import { money, shortId } from '@/utils/format'
import { VpaField, AmountField, Description, PaymentForm } from './PaymentFields'
import Badge from '@/components/common/Badge'
import Button from '@/components/common/Button'

export function SplitForm() {
  const [fields, setFields] = useState([0])
  const { balance } = useWallet()
  function split(data, key) {
    const participantVpas = fields.map(i => data['member' + i])
    if (new Set(participantVpas).size !== fields.length || participantVpas.includes(balance?.vpa)) {
      throw new Error('Enter unique addresses. Your share is already included.')
    }
    return tx.split({ participantVpas, description: data.description, amount: data.amount }, key)
  }
  return <PaymentForm action={split} submit="Create split" success="Bill split created">
    <Description/><AmountField/>
    <p className="text-muted">Split equally between {fields.length + 1} people, including you.</p>
    {fields.map((i, n) => <div key={i} className="flex items-end gap-2">
      <div className="grow"><VpaField name={'member' + i} label={'Member ' + (n + 1) + ' VPA'}/></div>
      {fields.length > 1 && <Button variant="outline" aria-label="Remove participant" onClick={() => setFields(fields.filter(k => k !== i))}><X size={16}/></Button>}
    </div>)}
    {fields.length < 49 && <button type="button" className="link" onClick={() => setFields([...fields, fields.at(-1)+1])}><Plus size={16}/>Add participant</button>}
  </PaymentForm>
}

export default function BillSplitCard({ shares }) {
  const { user, show } = useWallet()
  const paid = shares.filter(i => i.status === 'PAID').length
  return <article className="panel space-y-4">
    <div className="row gap-4"><h2 className="break-all">{shares[0].description}</h2><span className="shrink-0 text-muted">{paid} of {shares.length} paid</span></div>
    <div className="h-2 overflow-hidden rounded-full bg-soft"><div className="h-full bg-brand" style={{ width: 100 * paid / shares.length + '%' }}/></div>
    {shares.map(s => <div className="row flex-wrap gap-3" key={s.id}>
      <span title={s.payer}>{s.payer === user.id ? 'You' : shortId(s.payer)}</span>
      <div className="flex items-center gap-3"><strong>{money(s.amount)}</strong><Badge status={s.status}/>
        {s.status === 'PENDING' && user.id === s.payer && <Button onClick={() => show('send',{ share: s })}>Settle</Button>}
      </div>
    </div>)}
  </article>
}
