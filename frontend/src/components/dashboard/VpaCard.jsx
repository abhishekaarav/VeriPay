import { Copy, Check } from 'lucide-react'
import { useState } from 'react'
import { useWallet } from '@/hooks/useWallet'

export default function VpaCard() {
  const { balance, toast } = useWallet()
  const [copied, setCopied] = useState(false)
  async function copy() {
    try {
      await navigator.clipboard.writeText(balance.vpa)
      setCopied(true)
      toast('Wallet address copied')
      setTimeout(() => setCopied(false), 2000)
    } catch { toast('Select the wallet address to copy it manually.') }
  }
  return <div className="flex min-w-0 max-w-full items-center gap-2 text-[13px] font-medium">
    <span className="shrink-0 opacity-70">VPA</span>
    <span className="select-all truncate">{balance?.vpa || '—'}</span>
    <button className="shrink-0 p-1 opacity-90 hover:opacity-100" disabled={!balance} aria-label="Copy VPA" onClick={copy}>
      {copied ? <Check size={15}/> : <Copy size={15}/>}
    </button>
  </div>
}
