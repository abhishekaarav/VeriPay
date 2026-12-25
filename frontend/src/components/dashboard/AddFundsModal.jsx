import { useState } from 'react'
import Button from '@/components/common/Button'
import { ErrorText } from '@/components/common/Loader'
import { walletService } from '@/services/walletService'
import { useWallet } from '@/hooks/useWallet'
import { useTask } from '@/hooks/useTask'
import { amount, money, compact } from '@/utils/format'

export default function AddFundsModal() {
  const [value, setValue] = useState('')
  const { run, busy, error } = useTask()
  const { load, toast, hide, balance } = useWallet()
  function submit(e) {
    e.preventDefault()
    run(async () => {
      const sum = amount(value, 100000)
      await walletService.add(sum)
      load('balance','notices')
      toast(money(sum) + ' added to wallet')
      hide()
    })
  }
  return <form onSubmit={submit} className="stack">
    <div className="row text-muted">Available balance<strong className="text-ink">{balance ? money(balance.balance) : '—'}</strong></div>
    <label>Amount (₹)<input autoFocus required inputMode="decimal" placeholder="0.00" value={value} onChange={e => setValue(e.target.value)}/></label>
    <div className="grid grid-cols-3 gap-2">{[500,1000,2000].map(n => <Button key={n} variant="soft" onClick={() => setValue(String(n))}>{compact(n)}</Button>)}</div>
    <p className="text-sm text-muted">Adds mock funds for local testing. No bank account is charged.</p>
    <ErrorText>{error}</ErrorText>
    <Button type="submit" busy={busy}>Add to wallet</Button>
  </form>
}
