import { transactionService } from '@/services/transactionService'
import { VpaField, AmountField, Description, PaymentForm } from './PaymentFields'

export default function RequestMoneyForm() {
  return <PaymentForm action={transactionService.request} submit="Send request" success="Payment request sent">
    <VpaField label="Payer VPA" name="payerVpa"/><AmountField/><Description/>
  </PaymentForm>
}
