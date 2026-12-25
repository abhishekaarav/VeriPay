import { useRef, useState } from 'react'
import { Eye, EyeOff } from 'lucide-react'

export function DigitInput({ length, value, onChange, label, secret, autoFocus }) {
  const [visible, setVisible] = useState(false)
  const ref = useRef()
  return <div className="space-y-2">
    <div className="row"><label className="label" onClick={() => ref.current.focus()}>{label}</label>
      {secret && <button type="button" className="text-muted" aria-label={visible ? 'Hide PIN' : 'Show PIN'} onClick={() => setVisible(v => !v)}>
        {visible ? <EyeOff size={17}/> : <Eye size={17}/>}</button>}
    </div>
    <div className="digit-grid" style={{ gridTemplateColumns: 'repeat(' + length + ', minmax(0, 1fr))' }}>
      {Array.from({ length }, (_, i) => <span key={i} aria-hidden="true" className={i === value.length ? 'current' : ''}>
        {value[i] ? secret && !visible ? '●' : value[i] : ''}
      </span>)}
      <input ref={ref} aria-label={label} type={secret ? 'password' : 'text'} autoFocus={autoFocus}
        autoComplete={secret ? 'new-password' : 'one-time-code'} inputMode="numeric"
        required pattern={'[0-9]{' + length + '}'} value={value} onChange={e => onChange(e.target.value.replace(/\D/g, '').slice(0, length))}/>
    </div>
  </div>
}

export default function MpinPad(props) {
  return <DigitInput label="4-digit MPIN" {...props} length={4} secret />
}
