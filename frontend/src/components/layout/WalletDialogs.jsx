import { useSelector } from 'react-redux'
import { useWallet } from '@/hooks/useWallet'
import Modal from '@/components/common/Modal'
import Button from '@/components/common/Button'
import Avatar from '@/components/common/Avatar'
import AddFundsModal from '@/components/dashboard/AddFundsModal'
import MyQrModal from '@/components/qr/MyQrModal'
import LiveQrScanner from '@/components/qr/LiveQrScanner'
import SendMoneyForm from '@/components/payments/SendMoneyForm'
import RequestMoneyForm from '@/components/payments/RequestMoneyForm'
import { SplitForm } from '@/components/payments/BillSplitCard'
import AutoPayForm from '@/components/payments/AutoPayForm'
import PaymentResult from '@/components/payments/PaymentResult'
import { TransactionDetail } from '@/components/transactions/TransactionTable'
import DisputeModal from '@/components/transactions/DisputeModal'
import { FraudReview } from '@/components/admin/FlaggedTxTable'
import DisputeReviewModal from '@/components/admin/DisputeReviewModal'
import { NotificationList } from './NotificationBell'
import { SecurityDetails } from './Sidebar'

function Account() {
  const { profile, balance, user, enter, hide, navigate, show } = useWallet()
  return <div className="stack">
    <div className="flex items-center gap-3">
      <Avatar index={user.demo ? 6 : -1} name={profile?.name} size={54}/>
      <div className="min-w-0 break-all"><h2>{profile?.name}</h2><p className="text-muted">{balance?.vpa}</p></div>
    </div>
    {user.demo && <p className="text-muted">This demo uses sample funds and transactions in this tab. Sign in to connect your own wallet.</p>}
    <Button variant="soft" onClick={() => show('settings')}>Payment settings</Button>
    {user.demo ? <>
      <Button onClick={() => { hide(); navigate('/login') }}>Sign in</Button>
      <Button variant="outline" onClick={() => { hide(); navigate('/register') }}>Create account</Button>
    </> : <Button onClick={() => enter(null,false,'/login')}>Sign out</Button>}
  </div>
}

function Help() {
  const { show, user } = useWallet()
  return <div className="stack">
    {user.demo && <p className="surface-inset">Use MPIN 1234 and OTP 123456 in this demo. You can change the demo MPIN for this tab.</p>}
    <h3>Forgot your MPIN?</h3>
    <p>Open Settings and request a one-time code to set a new MPIN. Local testing codes appear in the user-wallet-service logs.</p>
    <button className="link" onClick={() => show('settings')}>Open settings</button>
    <h3>Need help with a payment?</h3>
    <p>Select a transaction for its receipt or raise a dispute on a failed, flagged or blocked outgoing payment. You can also ask VeriPay AI in English or Hinglish.</p>
  </div>
}

function Search() {
  const { hide, navigate } = useWallet()
  return <form className="stack" onSubmit={e => {
    e.preventDefault()
    const query = new FormData(e.currentTarget).get('query').trim()
    hide()
    navigate('/transactions?q=' + encodeURIComponent(query))
  }}>
    <input aria-label="Search" name="query" autoFocus required placeholder="Name, category or transaction ID"/>
    <Button type="submit">Search</Button>
  </form>
}

const dialogs = {
  account: ['My account', Account], help: ['Help & support', Help], settings: ['Settings', SecurityDetails],
  search: ['Search transactions', Search], notices: ['Notifications', NotificationList],
  funds: ['Add money', AddFundsModal], myQR: ['My QR', MyQrModal], scan: ['Scan & pay', LiveQrScanner],
  send: ['Send money', SendMoneyForm], request: ['Request money', RequestMoneyForm],
  split: ['Split a bill', SplitForm], autopay: ['Schedule payment', AutoPayForm], result: ['Payment status', PaymentResult],
  transaction: ['Transaction details', TransactionDetail], dispute: ['Raise a dispute', DisputeModal],
  review: ['Review dispute', DisputeReviewModal], fraud: ['Risk review', FraudReview],
}

export default function WalletDialogs() {
  const popup = useSelector(state => state.ui.popup)
  const { hide, user } = useWallet()
  if (!popup || (['review','fraud'].includes(popup.type) && user.role !== 'ROLE_ADMIN')) return null
  const [title, Content] = dialogs[popup.type]
  return <Modal key={popup.type} title={title} onClose={hide}><Content {...popup}/></Modal>
}
