import { useTask } from '@/hooks/useTask'
import { useWallet } from '@/hooks/useWallet'
import { transactionService } from '@/services/transactionService'
import { money, txName } from '@/utils/format'
import Button from '@/components/common/Button'
import { ErrorText } from '@/components/common/Loader'

export default function DisputeModal({ tx }) {
  const { run, busy, error } = useTask()
  const { toast, hide, user, navigate } = useWallet()
  function submit(e) {
    e.preventDefault()
    const reason = new FormData(e.currentTarget).get('reason').trim()
    run(async key => {
      if (!reason) throw new Error('Enter a reason.')
      await transactionService.dispute({ transferId: tx.id, reason }, key)
      toast('Dispute submitted for review')
      hide()
      navigate('/disputes')
    })
  }
  return <form className="stack" onSubmit={submit}>
    <div className="surface-inset"><strong>{txName(tx,user.id)} · {money(tx.amount)}</strong><p className="break-all text-sm text-muted">{tx.id}</p></div>
    <label>What happened?<textarea name="reason" required rows={4} maxLength={500} placeholder="Avoid including your MPIN or OTP."/></label>
    <ErrorText>{error}</ErrorText><Button busy={busy} type="submit">Submit dispute</Button>
  </form>
}
