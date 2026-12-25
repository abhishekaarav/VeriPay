import { useWallet } from '@/hooks/useWallet'
import { useTask } from '@/hooks/useTask'
import { transactionService } from '@/services/transactionService'
import Button from '@/components/common/Button'
import { ErrorText } from '@/components/common/Loader'

export default function DisputeReviewModal({ ticket }) {
  const { hide, toast } = useWallet()
  const { run, busy, error } = useTask()
  const decide = decision => run(async key => {
    await transactionService.reviewDispute(ticket.id,decision,key)
    hide()
    toast(decision === 'APPROVE' ? 'Dispute approved' : 'Dispute rejected')
  })
  return <div className="stack">
    <p className="break-all text-muted">Transaction {ticket.transferId}</p>
    <p className="surface-inset break-words">{ticket.reason}</p>
    <p>Approval refunds eligible funds. The decision is final.</p>
    <ErrorText>{error}</ErrorText>
    <div className="grid gap-2 sm:grid-cols-2">
      <Button variant="outline" disabled={busy} onClick={() => decide('REJECT')}>Reject</Button>
      <Button busy={busy} onClick={() => decide('APPROVE')}>Approve refund</Button>
    </div>
  </div>
}
