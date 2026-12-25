import { LoaderCircle } from 'lucide-react'

export default function Button({ children, busy, disabled, variant = 'primary', className = '', type = 'button', ...props }) {
  return <button type={type} className={'btn btn-' + variant + ' ' + className}
    disabled={disabled || busy} aria-busy={busy || undefined} {...props}>
    {busy && <LoaderCircle className="animate-spin" size={18} />}
    {children}
  </button>
}
