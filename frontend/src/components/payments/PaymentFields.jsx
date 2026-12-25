import { useWallet } from '@/hooks/useWallet'
import { VPA_PATTERN } from '@/constants'
import { amount } from '@/utils/format'
import { useTask } from '@/hooks/useTask'
import Button from '@/components/common/Button'
import { ErrorText } from '@/components/common/Loader'

export function VpaField({ label = 'Recipient VPA', name = 'vpa', value }) {
  return <label>{label}
    <input name={name} required autoCapitalize="none" spellCheck="false" placeholder="name@veripay" pattern={VPA_PATTERN}
      defaultValue={value} title="Use a valid address ending in @veripay"/>
  </label>
}

export function AmountField({ value }) {
  return <label>Amount (₹)<input name="amount" inputMode="decimal" required placeholder="0.00" defaultValue={value}/></label>
}

export function Description() {
  return <label>What's it for?<input name="description" placeholder="Dinner, groceries, rent…" required maxLength={100} pattern=".*\S.*"/></label>
}

export function PaymentForm({ action, submit, success, children }) {
  const { run, busy, error } = useTask()
  const { toast, hide, load, balance } = useWallet()
  function pay(event) {
    event.preventDefault()
    const data = Object.fromEntries(new FormData(event.currentTarget))
    run(async key => {
      if ([data.vpa, data.payerVpa].includes(balance?.vpa) && balance) throw new Error('Choose a different wallet.')
      await action({ ...data, amount: amount(data.amount) }, key)
      load('requests','notices')
      toast(success)
      hide()
    })
  }
  return <form onSubmit={pay} className="stack">{children}<ErrorText>{error}</ErrorText><Button busy={busy} type="submit">{submit}</Button></form>
}
