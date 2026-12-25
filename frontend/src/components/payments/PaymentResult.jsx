import { useEffect, useState } from 'react'
import { CircleCheck, Clock, ShieldAlert } from 'lucide-react'
import { transactionService } from '@/services/transactionService'
import { useWallet } from '@/hooks/useWallet'
import Button from '@/components/common/Button'
import { money, title } from '@/utils/format'
import { ORDERS } from '@/constants'

export default function PaymentResult({ result }) {
  const [tx, setTx] = useState(result)
  const { load, show, hide } = useWallet()
  useEffect(() => {
    let cancelled = false, timer, attempts = 0
    const follow = async () => {
      if (cancelled || attempts++ >= 12) return
      try {
        const updated = await transactionService.get(result.id)
        if (cancelled) return
        setTx(updated)
        if (updated.status !== 'PENDING') {
          load('history','balance','requests','notices')
          return
        }
      } catch { if (cancelled) return }
      timer = setTimeout(follow, 2000)
    }
    timer = setTimeout(follow, 1000)
    return () => { cancelled = true; clearTimeout(timer) }
  }, [result.id])
  const Icon = tx.status === 'SUCCEEDED' ? CircleCheck : tx.status === 'PENDING' ? Clock : ShieldAlert
  return <div className="stack text-center">
    <Icon size={46} className="mx-auto text-brand"/>
    <h2>Payment {ORDERS[tx.status]?.toLowerCase() || tx.status}</h2>
    <p className="text-3xl font-bold">{money(tx.amount)}</p>
    {tx.status === 'PENDING' && <p className="text-muted">Check Transactions for the final status before trying again.</p>}
    {tx.failure && <p>{title(tx.failure)}</p>}
    <p className="break-all text-xs text-muted">{tx.id}</p>
    {tx.sender && <Button variant="soft" onClick={() => show('transaction',{ tx })}>View receipt</Button>}
    <Button onClick={hide}>Done</Button>
  </div>
}
