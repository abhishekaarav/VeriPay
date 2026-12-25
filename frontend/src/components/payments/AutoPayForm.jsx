import { transactionService as tx } from '@/services/transactionService'
import { localDay, title } from '@/utils/format'
import { VpaField, AmountField, PaymentForm } from './PaymentFields'

export default function AutoPayForm() {
  const create = (data, key) => {
    const date = new Date(data.nextRun)
    if (date <= new Date()) throw new Error('Select a future time.')
    return tx.autopay({ ...data, nextRun: date.toISOString() }, key)
  }
  return <PaymentForm action={create} success="AutoPay reminder scheduled" submit="Schedule reminder">
    <p className="text-muted">Receive a reminder when payment is due. Your wallet won't be debited automatically.</p>
    <VpaField/><AmountField/>
    <label>Frequency<select name="frequency">{['ONCE','DAILY','WEEKLY','MONTHLY'].map(f => <option key={f} value={f}>{title(f)}</option>)}</select></label>
    <label>Next reminder · local time<input type="datetime-local" min={localDay(new Date()) + 'T00:00'} name="nextRun" required/></label>
  </PaymentForm>
}
