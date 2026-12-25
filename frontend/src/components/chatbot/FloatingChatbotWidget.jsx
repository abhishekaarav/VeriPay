import { useEffect, useRef, useState } from 'react'
import { ArrowUp, Sparkles, X } from 'lucide-react'
import { useWallet } from '@/hooks/useWallet'
import { aiService } from '@/services/aiService'
import { useTask } from '@/hooks/useTask'
import { ErrorText } from '@/components/common/Loader'
import { title } from '@/utils/format'

export default function FloatingChatbotWidget() {
  const [visible, setVisible] = useState(false)
  const [messages,setMessages] = useState([])
  const [language,setLanguage] = useState('')
  const [draft,setDraft] = useState('')
  const { user } = useWallet()
  const { busy, run, error } = useTask()
  const bottom = useRef()
  useEffect(() => { if (visible) bottom.current?.scrollIntoView({ block: 'nearest' }) }, [messages, visible, busy])
  function send(raw) {
    const message = raw.trim()
    if (!message || busy) return
    setDraft('')
    setMessages(list => [...list, { mine:true, text:message }])
    run(async () => {
      const { answer, sources } = await aiService.chat(message,language)
      setMessages(list => [...list,{ text:answer, sources }])
    })
  }
  if (!visible) return <button className="chat-launch" title="Ask VeriPay AI" aria-label="Ask VeriPay AI" onClick={() => setVisible(true)}><Sparkles size={24} fill="currentColor"/></button>
  return <section className="chat" aria-label="VeriPay AI" onKeyDown={e => { if (e.key === 'Escape') setVisible(false) }}>
    <header className="row border-b p-4">
      <div className="flex items-center gap-2"><Sparkles size={19} className="text-brand"/><strong>VeriPay AI</strong></div>
      <div className="flex gap-2"><select className="!w-auto !p-1.5 !text-xs" aria-label="Chat language" value={language} onChange={e => setLanguage(e.target.value)}>
        <option value="">Auto</option><option value="ENGLISH">English</option><option value="HINGLISH">Hinglish</option>
      </select><button className="icon-btn" onClick={() => setVisible(false)} aria-label="Close chat"><X size={18}/></button></div>
    </header>
    <div role="log" className="min-h-0 flex-1 space-y-3 overflow-y-auto p-4">
      <p className="bubble">Hi! Ask about payments, your balance, or disputes in English or Hinglish. {user.demo && 'You’re using sample data.'}</p>
      {!messages.length && ['What is my balance?', 'MPIN kaise reset karu?', 'Why was my payment flagged?'].map(q =>
        <button key={q} className="block rounded-xl border px-3 py-2 text-left text-brand" onClick={() => send(q)}>{q}</button>)}
      {messages.map((m,i) => <div key={i} className={'bubble ' + (m.mine ? 'mine' : '')}>{m.text}
        {m.sources?.map(source => <details key={source.topic} className="mt-2 text-xs">
          <summary className="cursor-pointer text-brand">{title(source.topic.replaceAll('-',' '))}</summary>{source.snippet}
        </details>)}
      </div>)}
      {busy && <p className="text-muted">Checking…</p>}<ErrorText>{error}</ErrorText><div ref={bottom}/>
    </div>
    <form className="border-t p-4" onSubmit={e => { e.preventDefault(); send(draft) }}>
      <div className="flex gap-2"><input autoFocus aria-label="Ask VeriPay" maxLength={1000} placeholder="Ask VeriPay…" value={draft} onChange={e => setDraft(e.target.value)}/>
        <button disabled={busy || !draft.trim()} aria-label="Send message" className="btn btn-primary !px-3"><ArrowUp size={19}/></button></div>
      <div className="mt-2 text-center text-xs text-muted">Never share an OTP or MPIN here.</div>
    </form>
  </section>
}
