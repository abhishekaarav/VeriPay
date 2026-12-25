import { useState } from 'react'
import { Eye, EyeOff, Plus, QrCode } from 'lucide-react'
import { useWallet } from '@/hooks/useWallet'
import { money } from '@/utils/format'
import VpaCard from './VpaCard'

function Contours() {
  return <svg viewBox="0 0 510 280" preserveAspectRatio="none" aria-hidden="true" className="pointer-events-none absolute inset-0 size-full">
    <defs>
      <linearGradient id="thread" x1=".12" x2=".94" y1="1" y2=".1">
        <stop stopColor="#b0aaff" stopOpacity=".02"/><stop offset=".45" stopColor="#cac2ff" stopOpacity=".56"/>
        <stop offset=".74" stopColor="#fff" stopOpacity=".82"/><stop offset="1" stopColor="#fecbff" stopOpacity=".25"/>
      </linearGradient>
    </defs>
    <g fill="none" stroke="url(#thread)" strokeWidth=".85">
      {Array.from({ length: 64 }, (_, i) => <path key={i} d={`M${-80+i*4} 325 C${76+i*4} ${180+i*1.8}, ${236+i*4} ${355-i*6.6}, ${570} ${16+i*3.7}`}/>)}
    </g>
    <g fill="none" stroke="white" strokeWidth=".55" opacity=".15">
      {Array.from({ length: 37 }, (_, i) => <path key={i} d={`M${110+i*7} -50 Q${460-i*4} ${30+i*4} 540 ${190-i*4}`}/>)}
    </g>
  </svg>
}

export default function BalanceCard() {
  const { balance, problems, show, load } = useWallet()
  const [hidden, setHidden] = useState(localStorage.getItem('hide-balance') === 'yes')
  const [whole, cents] = money(balance?.balance || 0).split('.')
  return <section className="balance">
    <Contours/>
    <div className="relative flex h-full flex-col items-start">
      <div className="row w-full">
        <div className="flex items-center gap-2 font-medium text-white/90">
          Wallet balance
          <button onClick={() => { localStorage.setItem('hide-balance', hidden ? 'no' : 'yes'); setHidden(!hidden) }}
            aria-label={hidden ? 'Show balance' : 'Hide balance'}>{hidden ? <EyeOff size={17}/> : <Eye size={17}/>}</button>
        </div>
        <img alt="" className="size-8 brightness-0 invert opacity-80" src="/veripay.svg"/>
      </div>
      <div className="balance-number">{!balance ? '—' : hidden ? '₹ ••••••' : <>{whole}<span>.{cents}</span></>}</div>
      {problems.balance ? <button className="underline" onClick={() => load('balance')}>Balance unavailable · Retry</button>
        : <VpaCard/>}
      <div className="mt-auto flex w-full gap-3 pt-6">
        <button className="btn !bg-white !text-[#5340d9]" onClick={() => show('funds')}><Plus size={18} strokeWidth={2.6}/>Add money</button>
        <button className="btn border border-white/40 !bg-white/10 !text-white backdrop-blur" disabled={!balance} onClick={() => show('myQR')}><QrCode size={17}/>My QR</button>
      </div>
    </div>
  </section>
}
