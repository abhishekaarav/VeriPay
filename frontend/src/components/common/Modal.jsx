import { useEffect, useId, useRef } from 'react'
import { createPortal } from 'react-dom'
import { X } from 'lucide-react'

export default function Modal({ title, children, onClose, wide = false, busy = false }) {
  const ref = useRef(null)
  const id = useId()
  useEffect(() => {
    const dialog = ref.current
    dialog.showModal()
    const last = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => { dialog.close(); document.body.style.overflow = last }
  }, [])
  return createPortal(
    <dialog aria-labelledby={id} ref={ref} onCancel={event => { event.preventDefault(); if (!busy) onClose() }}
      onClick={e => { if (e.target === ref.current && !busy) onClose() }}
      className={'modal ' + (wide ? 'wide' : '')}>
      <div className="space-y-5 p-5 sm:p-7">
        <header className="row gap-3">
          <h2 id={id}>{title}</h2>
          <button type="button" className="icon-btn" aria-label="Close" disabled={busy} onClick={onClose}><X size={19} /></button>
        </header>
        {children}
      </div>
    </dialog>, document.body)
}
