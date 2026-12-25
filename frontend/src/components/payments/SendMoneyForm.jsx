import { useState } from 'react'
import { ArrowRight, LockKeyhole, ScanLine } from 'lucide-react'
import { CATEGORIES } from '@/constants'
import { transactionService as tx } from '@/services/transactionService'
import { useWallet } from '@/hooks/useWallet'
import { useTask } from '@/hooks/useTask'
import { amount, money, shortId } from '@/utils/format'
import Button from '@/components/common/Button'
import MpinPad from '@/components/auth/MpinPad'
import { ErrorText } from '@/components/common/Loader'
import { AmountField, VpaField } from './PaymentFields'

function remember(user, address) {
  const key = 'payees:' + user
  const recent = JSON.parse(localStorage.getItem(key) || '[]')
  localStorage.setItem(key, JSON.stringify([{ name: address.split('@')[0], vpa: address }, ...recent.filter(p => p.vpa !== address)].slice(0,5)))
}

export default function SendMoneyForm({ vpa, amount: initial, share }) {
  const [payment, setPayment] = useState(null)
  const [mpin, setMpin] = useState('')
  const [draft, setDraft] = useState({ vpa, amount: initial })
  const { run, busy, error, setError } = useTask()
  const { balance, user, show, hide, load, profile, navigate } = useWallet()
  const review = share || payment

  function prepare(e) {
    e.preventDefault()
    const data = Object.fromEntries(new FormData(e.currentTarget))
    setError('')
    try {
      if (data.vpa === balance?.vpa) throw new Error('Choose a different wallet.')
      const total = amount(data.amount)
      if (balance && total > balance.balance) throw new Error('Insufficient funds. Add money to your wallet first.')
      setDraft(data)
      setPayment({ ...data, amount: total })
    } catch (err) { setError(err.message) }
  }

  function confirm(e) {
    e.preventDefault()
    run(async key => {
      const result = share ? await tx.settle(share,mpin,key) : await tx.send({ ...payment, mpin },key)
      setMpin('')
      if (!share && !user.demo) {
        try { remember(user.id,payment.vpa) } catch {}
      }
      load('history','balance','requests','notices')
      show('result', { result })
    })
  }

  if (review) return <form onSubmit={confirm} className="stack">
    <div className="surface-inset text-center">
      <p className="text-muted">{share?.description || 'Sending to'}</p>
      <p className="my-1 break-all font-bold">{payment?.vpa || shortId(share.payee)}</p>
      <p className="my-3 font-display text-3xl font-bold">{money(review.amount)}</p>
    </div>
    {profile?.mpinSet === false ? <Button onClick={() => { hide(); navigate('/setup') }}>Set up MPIN to pay</Button> : <>
      <MpinPad autoFocus value={mpin} onChange={setMpin}/>
      {user.demo && <p className="text-xs text-muted">Demo MPIN is 1234 unless you changed it this session.</p>}
      <ErrorText>{error}</ErrorText>
      <Button busy={busy} disabled={mpin.length !== 4} type="submit"><LockKeyhole size={16}/>Pay {money(review.amount)}</Button>
    </>}
    {!share && <button type="button" disabled={busy} className="link justify-self-center" onClick={() => { setPayment(null); setMpin(''); setError('') }}>Edit details</button>}
  </form>

  return <form onSubmit={prepare} className="stack">
    <div className="flex items-end gap-2">
      <div className="grow"><VpaField value={draft.vpa}/></div>
      <Button variant="soft" aria-label="Scan a QR" onClick={() => show('scan')}><ScanLine size={21}/></Button>
    </div>
    <AmountField value={draft.amount}/>
    <label>Category<select name="category" defaultValue={draft.category}>{CATEGORIES.map(c => <option key={c} value={c.toUpperCase()}>{c}</option>)}</select></label>
    <ErrorText>{error}</ErrorText>
    <Button type="submit">Review payment <ArrowRight size={17}/></Button>
  </form>
}
