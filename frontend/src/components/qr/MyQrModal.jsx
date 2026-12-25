import { useState, useRef } from 'react'
import { QRCodeCanvas } from 'qrcode.react'
import { Download } from 'lucide-react'
import { useWallet } from '@/hooks/useWallet'
import Button from '@/components/common/Button'
import { qrText } from '@/utils/qr'

export default function MyQrModal() {
  const { balance, profile } = useWallet()
  const [value, setValue] = useState('')
  const canvas = useRef()
  if (!balance) return <p role="status">Wallet address unavailable. Refresh your balance and try again.</p>
  let uri
  try { uri = qrText(balance.vpa, profile?.name || 'VeriPay', value) } catch { uri = '' }
  function download() {
    const link = document.createElement('a')
    link.href = canvas.current.toDataURL('image/png')
    link.download = 'VeriPay-' + balance.vpa + '.png'
    link.click()
  }
  return <div className="stack">
    <div className="text-center"><strong>{profile?.name}</strong><p className="text-muted">{balance.vpa}</p></div>
    {uri ? <QRCodeCanvas value={uri} ref={canvas} className="mx-auto max-w-full rounded-xl" level="M" marginSize={4} size={560} style={{ width: 240, height: 'auto' }}/>
      : <p role="alert">Enter a valid amount in rupees.</p>}
    <label>Request amount in ₹ (optional)<input inputMode="decimal" placeholder="Any amount" value={value} onChange={e => setValue(e.target.value)}/></label>
    <Button disabled={!uri} onClick={download}><Download size={18}/>Download QR</Button>
  </div>
}
